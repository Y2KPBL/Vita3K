const express = require('express');
const cors = require('cors');
const axios = require('axios');
const fs = require('fs');
const path = require('path');

const app = express();

app.get('/ping', (req, res) => {
  res.status(200).send('CetusX API online');
});

app.use(cors());
app.use(express.json());

const PORT = process.env.PORT || 3000;
const MP_ACCESS_TOKEN = process.env.MP_ACCESS_TOKEN || '';
const DB_FILE = path.join(__dirname, 'db.json');

function calcTrophyXp(b, s, g, p) {
  return (b || 0) * 15 + (s || 0) * 30 + (g || 0) * 90 + (p || 0) * 300;
}

function calcTrophyLevel(xp) {
  if (!xp || xp <= 0) return 1;
  return Math.min(100, Math.max(1, 1 + Math.floor(xp / 300)));
}

function loadDB() {
  try {
    if (!fs.existsSync(DB_FILE)) {
      const initial = { users: {}, payments: {}, friends: {}, groups: {}, messages: [], feedbacks: [] };
      fs.writeFileSync(DB_FILE, JSON.stringify(initial, null, 2));
      return initial;
    }
    const parsed = JSON.parse(fs.readFileSync(DB_FILE, 'utf8'));
    return {
      users: parsed.users || {},
      payments: parsed.payments || {},
      friends: parsed.friends || {},
      groups: parsed.groups || {},
      messages: parsed.messages || [],
      feedbacks: parsed.feedbacks || []
    };
  } catch (e) {
    return { users: {}, payments: {}, friends: {}, groups: {}, messages: [], feedbacks: [] };
  }
}

function saveDB(data) {
  try {
    fs.writeFileSync(DB_FILE, JSON.stringify(data, null, 2));
  } catch (e) {
    console.error('Erro ao salvar DB:', e.message);
  }
}

function ensureUser(db, userId) {
  if (!db.users[userId]) {
    db.users[userId] = {
      userId,
      nickname: '',
      displayName: 'Jogador',
      avatarUrl: '',
      wallpaperId: 'default',
      isVip: false,
      isSupporter: false,
      isDev: false,
      unlockedThemes: [],
      bronzeTrophies: 0,
      silverTrophies: 0,
      goldTrophies: 0,
      platinumTrophies: 0,
      trophyXp: 0,
      trophyLevel: 1
    };
  }
  const u = db.users[userId];
  u.userId = userId;
  u.trophyXp = calcTrophyXp(u.bronzeTrophies, u.silverTrophies, u.goldTrophies, u.platinumTrophies);
  u.trophyLevel = calcTrophyLevel(u.trophyXp);
  return u;
}

function generatePassword() {
  return Math.random().toString(36).substring(2, 8).toUpperCase();
}
app.get('/', (req, res) => {
  res.json({ status: 'online', service: 'CetusX API v1.1.0' });
});

app.get('/api/profile', (req, res) => {
  const userId = String(req.query.userId || '').trim();
  if (!userId) return res.status(400).json({ error: 'userId obrigatorio' });
  const db = loadDB();
  const user = ensureUser(db, userId);
  saveDB(db);
  res.json({ user });
});

app.post('/api/profile/update', (req, res) => {
  const { userId, nickname, displayName, avatarUrl, wallpaperId } = req.body;
  if (!userId) return res.status(400).json({ error: 'userId obrigatorio' });

  const cleanNick = String(nickname || '').trim().replace(/^@+/, '');
  if (cleanNick && !/^[a-zA-Z0-9_]{3,16}$/.test(cleanNick)) {
    return res.status(400).json({ error: 'Use 3 a 16 letras, numeros ou _' });
  }

  const db = loadDB();
  if (cleanNick) {
    const lower = cleanNick.toLowerCase();
    for (const [id, u] of Object.entries(db.users)) {
      if (id !== userId && u.nickname && u.nickname.replace(/^@+/, '').toLowerCase() === lower) {
        return res.status(400).json({ error: 'Este @nickname ja esta em uso' });
      }
    }
  }

  const user = ensureUser(db, userId);
  if (cleanNick) user.nickname = cleanNick;
  if (displayName !== undefined && String(displayName).trim()) {
    user.displayName = String(displayName).trim();
  } else if (cleanNick && (!user.displayName || user.displayName === 'Jogador')) {
    user.displayName = cleanNick;
  }
  if (avatarUrl !== undefined) user.avatarUrl = avatarUrl;
  if (wallpaperId !== undefined) user.wallpaperId = wallpaperId;

  saveDB(db);
  res.json({ success: true, user });
});

app.post('/api/trophies/sync', (req, res) => {
  const { userId, bronzeTrophies, silverTrophies, goldTrophies, platinumTrophies } = req.body;
  if (!userId) return res.status(400).json({ error: 'userId obrigatorio' });

  const db = loadDB();
  const user = ensureUser(db, userId);
  user.bronzeTrophies = Number(bronzeTrophies) || 0;
  user.silverTrophies = Number(silverTrophies) || 0;
  user.goldTrophies = Number(goldTrophies) || 0;
  user.platinumTrophies = Number(platinumTrophies) || 0;
  user.trophyXp = calcTrophyXp(user.bronzeTrophies, user.silverTrophies, user.goldTrophies, user.platinumTrophies);
  user.trophyLevel = calcTrophyLevel(user.trophyXp);

  saveDB(db);
  res.json({ success: true, user });
});

app.post('/api/create-pix', async (req, res) => {
  const { userId, planType = 'vip' } = req.body;
  if (!userId) return res.status(400).json({ error: 'userId obrigatorio' });
  if (!MP_ACCESS_TOKEN) return res.status(500).json({ error: 'Token Mercado Pago ausente' });

  const prices = { vip: 5.00, supporter: 15.00, dev: 30.00 };
  const amount = prices[planType] || 5.00;
  const mpBase = ['https://api.mercadopago', 'com/v1/payments'].join('.');

  try {
    const idempotencyKey = `cetusx_${userId}_${Date.now()}`;
    const response = await axios.post(
      mpBase,
      {
        transaction_amount: amount,
        description: `CetusX ${planType.toUpperCase()}`,
        payment_method_id: 'pix',
        payer: { email: 'jogador@cetusx.app' },
        external_reference: `${userId}:${planType}`
      },
      {
        headers: {
          Authorization: `Bearer ${MP_ACCESS_TOKEN}`,
          'X-Idempotency-Key': idempotencyKey,
          'Content-Type': 'application/json'
        }
      }
    );

    const payment = response.data;
    const qrData = payment.point_of_interaction?.transaction_data || {};
    const db = loadDB();
    db.payments[payment.id] = {
      userId,
      planType,
      status: payment.status,
      createdAt: new Date().toISOString()
    };
    saveDB(db);

    res.json({
      paymentId: String(payment.id),
      status: payment.status,
      qrCode: qrData.qr_code || '',
      qrCodeBase64: qrData.qr_code_base64 || ''
    });
  } catch (err) {
    res.status(500).json({ error: 'Falha ao gerar Pix' });
  }
});

app.get('/api/check-vip', async (req, res) => {
  const userId = String(req.query.userId || '');
  const paymentId = String(req.query.paymentId || '');
  const db = loadDB();
  const user = userId ? ensureUser(db, userId) : null;

  if (user && (user.isVip || user.isSupporter || user.isDev)) {
    return res.json({ paid: true, isVip: true, status: 'approved' });
  }

  if (!MP_ACCESS_TOKEN || !paymentId) {
    return res.json({ paid: false, isVip: false, status: 'pending' });
  }

  const mpGetUrl = [`https://api.mercadopago`, `com/v1/payments/${paymentId}`].join('.');

  try {
    const response = await axios.get(mpGetUrl, {
      headers: { Authorization: `Bearer ${MP_ACCESS_TOKEN}` }
    });
    const payment = response.data;
    if (payment.status === 'approved' || payment.status === 'authorized') {
      const saved = db.payments[paymentId] || {};
      const uid = userId || saved.userId;
      const plan = saved.planType || 'vip';
      if (uid) {
        const u = ensureUser(db, uid);
        u.isVip = true;
        if (plan === 'supporter' || plan === 'dev') u.isSupporter = true;
        if (plan === 'dev') u.isDev = true;
      }
      saveDB(db);
      return res.json({ paid: true, isVip: true, status: 'approved' });
    }
    res.json({ paid: false, isVip: false, status: payment.status });
  } catch (e) {
    res.json({ paid: false, isVip: false, status: 'error' });
  }
});
app.get('/api/ranking', (req, res) => {
  const db = loadDB();
  const ranking = Object.keys(db.users)
    .map((id) => ensureUser(db, id))
    .filter((u) => u.nickname)
    .sort((a, b) => b.trophyXp - a.trophyXp)
    .slice(0, 100);
  res.json({ ranking });
});

app.post('/api/friends/add', (req, res) => {
  const { userId, targetNickname } = req.body;
  if (!userId || !targetNickname) return res.status(400).json({ error: 'Informe o @nickname' });

  const db = loadDB();
  const clean = String(targetNickname).trim().replace(/^@+/, '').toLowerCase();
  let targetId = null;

  for (const [id, u] of Object.entries(db.users)) {
    if (u.nickname && u.nickname.replace(/^@+/, '').toLowerCase() === clean) {
      targetId = id;
      break;
    }
  }

  if (!targetId) return res.status(404).json({ error: `Usuario @${clean} nao encontrado` });
  if (targetId === userId) return res.status(400).json({ error: 'Voce nao pode adicionar a si mesmo' });

  if (!db.friends[userId]) db.friends[userId] = [];
  if (!db.friends[targetId]) db.friends[targetId] = [];
  if (!db.friends[userId].includes(targetId)) db.friends[userId].push(targetId);
  if (!db.friends[targetId].includes(userId)) db.friends[targetId].push(userId);

  saveDB(db);
  res.json({ success: true, message: 'Amigo adicionado!' });
});

app.get('/api/friends', (req, res) => {
  const userId = String(req.query.userId || '');
  const db = loadDB();
  const ids = db.friends[userId] || [];
  const friends = ids.filter((id) => db.users[id]).map((id) => ensureUser(db, id));
  res.json({ friends });
});

app.post('/api/groups/create', (req, res) => {
  const { ownerId, name, isPrivate = false, category = 'Geral' } = req.body;
  if (!ownerId || !name || !String(name).trim()) {
    return res.status(400).json({ error: 'Informe o nome do grupo' });
  }

  const db = loadDB();
  const owner = ensureUser(db, ownerId);
  const groupId = `grp_${Date.now()}_${Math.random().toString(36).substring(2, 6)}`;
  const maxMembers = isPrivate ? 11 : 121;
  const password = isPrivate ? generatePassword() : '';

  const group = {
    groupId,
    name: String(name).trim().slice(0, 40),
    isPrivate: Boolean(isPrivate),
    category: String(category || 'Geral').trim(),
    password,
    ownerId,
    ownerNickname: owner.nickname || owner.displayName || 'Jogador',
    members: [ownerId],
    memberCount: 1,
    maxMembers
  };

  db.groups[groupId] = group;
  saveDB(db);
  res.json({ success: true, group });
});

app.post('/api/groups/join', (req, res) => {
  const { userId, groupId, password = '' } = req.body;
  if (!userId || !groupId) return res.status(400).json({ error: 'Dados incompletos' });

  const db = loadDB();
  const group = db.groups[groupId];
  if (!group) return res.status(404).json({ error: 'Grupo nao encontrado' });

  if (group.members.includes(userId)) {
    return res.json({ success: true, message: 'Voce ja esta no grupo' });
  }

  if (group.isPrivate && group.password !== String(password).trim().toUpperCase()) {
    return res.status(403).json({ error: 'Senha incorreta' });
  }

  if (group.members.length >= group.maxMembers) {
    return res.status(400).json({ error: 'Grupo lotado' });
  }

  group.members.push(userId);
  group.memberCount = group.members.length;
  saveDB(db);
  res.json({ success: true, message: 'Entrou no grupo!' });
});

app.get('/api/groups/public', (req, res) => {
  const category = String(req.query.category || '').trim().toLowerCase();
  const db = loadDB();
  let groups = Object.values(db.groups).filter((g) => !g.isPrivate);
  if (category && category !== 'todos' && category !== 'all') {
    groups = groups.filter((g) => String(g.category || '').toLowerCase() === category);
  }
  const safeGroups = groups.map((g) => ({
    ...g,
    memberCount: (g.members || []).length
  }));
  res.json({ groups: safeGroups });
});

app.get('/api/groups/mine', (req, res) => {
  const userId = String(req.query.userId || '');
  const db = loadDB();
  const groups = Object.values(db.groups)
    .filter((g) => (g.members || []).includes(userId))
    .map((g) => ({
      ...g,
      memberCount: (g.members || []).length
    }));
  res.json({ groups });
});
app.post('/api/chat/send', (req, res) => {
  const { senderId, targetId, isGroup = false, message } = req.body;
  if (!senderId || !targetId || !message || !String(message).trim()) {
    return res.status(400).json({ error: 'Mensagem invalida' });
  }

  const db = loadDB();
  const sender = ensureUser(db, senderId);
  const msg = {
    id: `${Date.now()}_${Math.random().toString(36).substring(2, 7)}`,
    senderId,
    targetId,
    isGroup: Boolean(isGroup),
    senderNickname: sender.nickname || 'Jogador',
    senderDisplayName: sender.displayName || sender.nickname || 'Jogador',
    isVip: Boolean(sender.isVip),
    isSupporter: Boolean(sender.isSupporter),
    isDev: Boolean(sender.isDev),
    trophyLevel: sender.trophyLevel || 1,
    message: String(message).trim().slice(0, 500),
    timestamp: Date.now()
  };

  db.messages.push(msg);
  if (db.messages.length > 2000) db.messages = db.messages.slice(-2000);
  saveDB(db);
  res.json({ success: true, message: msg });
});

app.get('/api/chat/messages', (req, res) => {
  const userId = String(req.query.userId || '');
  const targetId = String(req.query.targetId || '');
  const isGroup = String(req.query.isGroup || 'false') === 'true';

  const db = loadDB();
  const filtered = db.messages
    .filter((m) => {
      if (isGroup) return m.isGroup && m.targetId === targetId;
      return !m.isGroup && ((m.senderId === userId && m.targetId === targetId) || (m.senderId === targetId && m.targetId === userId));
    })
    .slice(-100);

  res.json({ messages: filtered });
});

app.post('/api/vip-feedback', (req, res) => {
  const { userId, nickname, message } = req.body;
  if (!message || !String(message).trim()) {
    return res.status(400).json({ error: 'Digite uma mensagem' });
  }
  const db = loadDB();
  const item = {
    id: `${Date.now()}_${Math.random().toString(36).substring(2, 7)}`,
    userId: userId || '',
    nickname: nickname || 'JogadorVIP',
    message: String(message).trim().slice(0, 600),
    timestamp: Date.now(),
    read: false
  };
  db.feedbacks.unshift(item);
  if (db.feedbacks.length > 200) db.feedbacks = db.feedbacks.slice(0, 200);
  saveDB(db);
  res.json({ success: true, feedback: item });
});

app.get('/api/vip-feedbacks', (req, res) => {
  const db = loadDB();
  res.json({ feedbacks: db.feedbacks || [] });
});

app.post('/api/vip-feedback/delete', (req, res) => {
  const { feedbackId } = req.body;
  const db = loadDB();
  db.feedbacks = (db.feedbacks || []).filter((f) => f.id !== feedbackId);
  saveDB(db);
  res.json({ success: true });
});

app.listen(PORT, () => {
  console.log(`CetusX API v1.1.0 rodando na porta ${PORT}`);
});
