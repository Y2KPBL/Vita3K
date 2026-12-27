// Vita3K emulator project
// Copyright (C) 2026 Vita3K team
//
// This program is free software; you can redistribute it and/or modify
// it under the terms of the GNU General Public License as published by
// the Free Software Foundation; either version 2 of the License, or
// (at your option) any later version.
//
// This program is distributed in the hope that it will be useful,
// but WITHOUT ANY WARRANTY; without even the implied warranty of
// MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
// GNU General Public License for more details.
//
// You should have received a copy of the GNU General Public License along
// with this program; if not, write to the Free Software Foundation, Inc.,
// 51 Franklin Street, Fifth Floor, Boston, MA 02110-1301 USA.

#include <display/functions.h>

#include <cheat/functions.h>
#include <ctrl/functions.h>
#include <dialog/state.h>
#include <display/state.h>
#include <emuenv/state.h>
#include <kernel/state.h>
#include <renderer/state.h>

#include <algorithm>
#include <chrono>
#include <motion/functions.h>
#include <touch/functions.h>
#include <util/log.h>

// Code heavily influenced by PPSSSPP's SceDisplay.cpp

static constexpr int NATIVE_VBLANK_RATE = 60;
// never below the native rate, the touch panel and the motion sensor are sampled on vblanks and must keep their 60 Hz
static constexpr int MIN_VBLANK_RATE = 40;
static constexpr int MAX_VBLANK_RATE = 240;
// The bit of the first display head in its vblank event
static constexpr SceUInt32 VBLANK_EVENT_BIT = 0x1;

static std::atomic<int> g_vip_target_fps{ 0 };

extern "C" void cetusx_set_target_fps(int fps) {
    g_vip_target_fps.store(fps, std::memory_order_relaxed);
}
static std::atomic<bool> g_cetusx_smart_frameskip{ false };
static std::atomic<int> g_cetusx_consecutive_skips{ 0 };
static auto g_cetusx_last_frame_time = std::chrono::steady_clock::now();
constexpr int CETUSX_MAX_CONSECUTIVE_SKIPS = 2;

extern "C" void cetusx_set_smart_frameskip(bool enabled) {
    g_cetusx_smart_frameskip.store(enabled, std::memory_order_relaxed);
    g_cetusx_consecutive_skips.store(0, std::memory_order_relaxed);
}

static bool cetusx_should_skip_frame(int target_fps) {
    if (!g_cetusx_smart_frameskip.load(std::memory_order_relaxed) || target_fps <= 0) {
        return false;
    }

    auto now = std::chrono::steady_clock::now();
    double elapsed_ms = std::chrono::duration<double, std::milli>(now - g_cetusx_last_frame_time).count();
    double budget_ms = 1000.0 / static_cast<double>(target_fps);

    if (elapsed_ms > (budget_ms + 2.0) && g_cetusx_consecutive_skips.load(std::memory_order_relaxed) < CETUSX_MAX_CONSECUTIVE_SKIPS) {
        g_cetusx_consecutive_skips.fetch_add(1, std::memory_order_relaxed);
        g_cetusx_last_frame_time = now;
        return true;
    }

    g_cetusx_consecutive_skips.store(0, std::memory_order_relaxed);
    g_cetusx_last_frame_time = now;
    return false;
}


static int current_vblank_rate(const DisplayState &display) {
    const int rate = display.vblank_rate.load();
    return std::clamp(rate > 0 ? rate : display.host_refresh_rate.load(), MIN_VBLANK_RATE, MAX_VBLANK_RATE);
}

static void vblank_sync_thread(EmuEnvState &emuenv) {
    DisplayState &display = emuenv.display;
    // what the game sees through sceDisplayGetVcount, it advances with the vblanks to stay in step with the wait functions
    double vcount_60hz = 0;
    double paused_redraw_credit = 0;
    int logged_rate = NATIVE_VBLANK_RATE;

    const cheat::JitInvalidate invalidate_jit = [&emuenv](uint32_t address, size_t size) {
        emuenv.kernel.invalidate_jit_cache(address, size);
    };

    while (!display.abort.load()) {
        const int rate = current_vblank_rate(display);
        display.active_vblank_rate = rate;
        // the rate can change while the app runs (settings, or the window moving to another screen)
        if (rate != logged_rate) {
            if (rate != NATIVE_VBLANK_RATE)
                LOG_WARN("Emulated vblank rate: {} Hz (setting: {}, host: {} Hz)", rate, display.vblank_rate.load(), display.host_refresh_rate.load());
            logged_rate = rate;
        }
        // the touch panel, the motion sensor and the cheats keep their 60 Hz whatever the vblank rate,
        // so the history they keep, their filters and their delays behave as they do on the console
        vcount_60hz += static_cast<double>(NATIVE_VBLANK_RATE) / rate;
        const uint64_t next_vcount = static_cast<uint64_t>(vcount_60hz);
        const bool native_vblank = next_vcount != display.vcount_60hz;
        {
            // Before the count goes up, so a read that waited for this vblank gets its samples
                            if (native_vblank) {
            touch_vsync_update(emuenv);
            refresh_motion(emuenv.motion, emuenv.ctrl, emuenv.cfg);
        }

        bool has_frame = false;
            {
                
                const std::lock_guard<std::mutex> guard_info(display.display_info_mutex);
                ++display.vblank_count;
                display.vcount_60hz = next_vcount;

                has_frame = static_cast<bool>(display.next_rendered_frame.base);

                // in this case, even though no new game frames are being rendered, we still need to update the screen
                if (emuenv.kernel.is_threads_paused() || (emuenv.common_dialog.status == SCE_COMMON_DIALOG_STATUS_RUNNING)) {
                    // only display the UI/common dialog at 30 fps
                    // this is necessary so that the command buffer processing doesn't get starved
                    // with vsync enabled and a screen with a refresh rate of 60Hz or less
                    // the credit grows by 30 every second whatever the vblank rate, so the average stays at 30 fps
                    paused_redraw_credit += 30.0 / rate;
                    if (paused_redraw_credit >= 1.0) {
                        paused_redraw_credit -= 1.0;
                        emuenv.renderer->should_display = true;
                    }
                }
            }

            if (native_vblank) {
                if (has_frame)
                    emuenv.cheat.count_frame();

                // Cheat codes are re-applied on every vblank, the same way the Vita cheat plugins do.
                // The pad is read here rather than taken from the game, which may stop reading it while a button is held.
                cheat::set_buttons(emuenv.cheat, ctrl_peek_buttons(emuenv, 1));
                cheat::apply(emuenv.cheat, emuenv.mem, invalidate_jit);
            }

            // Wakes the display waits and notifies the vblank start callbacks
            // they follow the emulated vblank rate, this is what lets an app run above 60 FPS
            if (const SimpleEventRef event = emuenv.kernel.kernel_objects.find<SimpleEvent>(display.vblank_event))
                event->pulse_and_notify(VBLANK_EVENT_BIT, 0);
        }
                const int target_fps = g_vip_target_fps.load(std::memory_order_relaxed);
        const int effective_pacing_fps = (target_fps > 0) ? target_fps : rate;
        const auto now_us = std::chrono::duration_cast<std::chrono::microseconds>(std::chrono::steady_clock::now().time_since_epoch()).count();
        const int64_t micro_per_frame = 1000000LL / effective_pacing_fps;
        const int64_t time_left = micro_per_frame - (now_us % micro_per_frame);
        if (time_left > 500) {
            std::this_thread::sleep_for(std::chrono::microseconds(time_left - 250));
        }
    }
}

void start_sync_thread(EmuEnvState &emuenv) {
    // The kernel owns the event, in the table no guest UID reaches
    emuenv.display.vblank_event = emuenv.kernel.kernel_objects.add(SimpleEventRef::make(0, "SceDisplayVblank", 0, 0), emuenv.kernel.get_next_uid());
    emuenv.display.vblank_thread = std::make_unique<std::thread>(vblank_sync_thread, std::ref(emuenv));
}

SceInt32 wait_vblank_start(EmuEnvState &emuenv, ThreadState &thread, int count, bool callbacks) {
    // The reference keeps the event alive while the thread waits on it
    const SimpleEventRef event = emuenv.kernel.kernel_objects.find<SimpleEvent>(emuenv.display.vblank_event);
    if (!event)
        return SCE_KERNEL_ERROR_UNKNOWN_EVENT_ID;
    // A wait in a callback goes one level deeper and starts from the base of the wait around it
    uint64_t &depth = thread.display.waits.depth;
    auto &bases = thread.display.waits.bases;
    const uint64_t base = bases[std::min<size_t>(depth, std::size(bases) - 1)];
    ++depth;
    SceInt32 result;
    uint64_t now;
    do {
        result = event->wait(thread, VBLANK_EVENT_BIT, nullptr, nullptr, nullptr, callbacks);
        now = emuenv.display.vblank_count;
    } while (result >= 0 && static_cast<int64_t>(now - base) < count);
    --depth;
    if (depth < std::size(bases))
        bases[depth] = now;
    return result;
}

SceInt32 wait_until_vblank(EmuEnvState &emuenv, ThreadState &thread, uint64_t target, bool callbacks) {
    const SimpleEventRef event = emuenv.kernel.kernel_objects.find<SimpleEvent>(emuenv.display.vblank_event);
    if (!event)
        return SCE_KERNEL_ERROR_UNKNOWN_EVENT_ID;
    while (emuenv.display.vblank_count < target) {
        if (const SceInt32 result = event->wait(thread, VBLANK_EVENT_BIT, nullptr, nullptr, nullptr, callbacks); result < 0)
            return result;
    }
    return SCE_KERNEL_OK;
}

void set_next_rendered_frame(EmuEnvState &emuenv, const DisplayFrameInfo &frame, const bool next_vblank) {
    // Order the lock the vblank thread counts in, as the vblank the frame is shown at stays exact
    const std::lock_guard<std::mutex> lock(emuenv.display.display_info_mutex);
    emuenv.display.next_rendered_frame = frame;
    emuenv.display.last_setframe_vblank_count = emuenv.display.vblank_count + (next_vblank ? 1 : 0);

    const int target_fps = g_vip_target_fps.load(std::memory_order_relaxed);
    if (cetusx_should_skip_frame(target_fps)) {
        emuenv.renderer->should_display = false;
        return;
    }

    emuenv.renderer->should_display = true;
}

void set_next_rendered_frame(EmuEnvState &emuenv, const DisplayFrameInfo &frame, const bool next_vblank) {
    // Under the lock the vblank thread counts in, so the vblank the frame is shown at stays exact
    const std::lock_guard<std::mutex> lock(emuenv.display.display_info_mutex);
    emuenv.display.next_rendered_frame = frame;
    emuenv.display.last_setframe_vblank_count = emuenv.display.vblank_count + (next_vblank ? 1 : 0);
    emuenv.renderer->should_display = true;
}

void DisplayState::deinit(KernelState &kernel) {
    abort = true;
    if (vblank_thread && vblank_thread->joinable())
        vblank_thread->join();

    vblank_thread.reset();
    abort = false;
    // The vblank thread has stopped. Removing the event ends any wait left on it and drops the
    // registered callbacks.
    kernel.kernel_objects.remove<SimpleEvent>(vblank_event, 0);
    vblank_event = 0;

    {
        const std::lock_guard<std::mutex> guard(display_info_mutex);
        next_rendered_frame = {};
    }

    vblank_count = 0;
    vcount_60hz = 0;
    last_setframe_vblank_count = 0;

    vblank_rate = 60;
}
