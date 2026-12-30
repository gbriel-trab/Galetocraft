/* Estúdio de animação do Galetocraft: lê o modelo (.geo.json), a textura e os clipes (.animation.json) e desenha
 * do jeito que o jogo desenha, sem abrir o jogo. Serve em duas casas: na linha de comando (filmar.mjs) e na página.
 *
 * Contas iguais às do GeckoLib 5.4.5 (BakedModelFactory, AnimationProcessor, RenderUtil):
 *  - espaço do Blockbench: pivô (-x, y, z), rotação (-rx, -ry, rz); a frente do bicho é -z;
 *  - quadro do clipe: rotação (-ax, -ay, az) SOMADA ao repouso, posição (-tx, ty, tz), escala;
 *  - por osso: anda, vai ao pivô, gira Z, depois Y, depois X, escala, volta do pivô.
 * Luz igual à das entidades do Minecraft: duas lâmpadas fixas, 0,6 de cada, 0,4 de fundo. */
(function (casa) {
'use strict';
const RAD = Math.PI / 180;

// ------------------------------------------------------------------ matrizes 3x4 (linhas), em Float64Array(12)
function mIdent() { return new Float64Array([1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0]); }
function mVezes(a, b, r) {
  r = r || new Float64Array(12);
  for (let i = 0; i < 3; i++) {
    const a0 = a[i * 4], a1 = a[i * 4 + 1], a2 = a[i * 4 + 2], a3 = a[i * 4 + 3];
    r[i * 4] = a0 * b[0] + a1 * b[4] + a2 * b[8];
    r[i * 4 + 1] = a0 * b[1] + a1 * b[5] + a2 * b[9];
    r[i * 4 + 2] = a0 * b[2] + a1 * b[6] + a2 * b[10];
    r[i * 4 + 3] = a0 * b[3] + a1 * b[7] + a2 * b[11] + a3;
  }
  return r;
}
/** Anda t, gira Rz·Ry·Rx (graus) e escala s em volta do pivô p. */
function mOsso(p, rx, ry, rz, t, s) {
  const cx = Math.cos(rx * RAD), sx = Math.sin(rx * RAD), cy = Math.cos(ry * RAD), sy = Math.sin(ry * RAD),
    cz = Math.cos(rz * RAD), sz = Math.sin(rz * RAD);
  const r = new Float64Array(12);
  const m = [cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx,
    sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx,
    -sy, cy * sx, cy * cx];
  for (let i = 0; i < 3; i++) {
    const a = m[i * 3] * s[0], b = m[i * 3 + 1] * s[1], c = m[i * 3 + 2] * s[2];
    r[i * 4] = a; r[i * 4 + 1] = b; r[i * 4 + 2] = c;
    r[i * 4 + 3] = p[i] + t[i] - (a * p[0] + b * p[1] + c * p[2]);
  }
  return r;
}
function mPonto(m, p) {
  return [m[0] * p[0] + m[1] * p[1] + m[2] * p[2] + m[3], m[4] * p[0] + m[5] * p[1] + m[6] * p[2] + m[7],
    m[8] * p[0] + m[9] * p[1] + m[10] * p[2] + m[11]];
}

// ------------------------------------------------------------------ modelo
const FACES = ['north', 'south', 'east', 'west', 'up', 'down'];
const NORMAL = { north: [0, 0, -1], south: [0, 0, 1], east: [1, 0, 0], west: [-1, 0, 0], up: [0, 1, 0], down: [0, -1, 0] };
function canto(face, a, b, u, v) {
  const dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
  switch (face) {
    case 'north': return [b[0] - u * dx, b[1] - v * dy, a[2]];
    case 'south': return [a[0] + u * dx, b[1] - v * dy, b[2]];
    case 'east': return [b[0], b[1] - v * dy, b[2] - u * dz];
    case 'west': return [a[0], b[1] - v * dy, a[2] + u * dz];
    case 'up': return [a[0] + u * dx, b[1], a[2] + v * dz];
    default: return [a[0] + u * dx, a[1], b[2] - v * dz];
  }
}
function uvCaixa(u, v, tam, espelho) {
  const [w, h, d] = tam.map(x => Math.floor(Math.abs(x) + 1e-4));
  let f = {
    east: [u, v + d, u + d, v + d + h], west: [u + d + w, v + d, u + 2 * d + w, v + d + h],
    up: [u + d + w, v + d, u + d, v], down: [u + d + 2 * w, v, u + d + w, v + d],
    south: [u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h], north: [u + d, v + d, u + d + w, v + d + h]
  };
  if (espelho) {
    [f.east, f.west] = [f.west, f.east];
    for (const k in f) { const a = f[k]; f[k] = [a[2], a[1], a[0], a[3]]; }
  }
  return f;
}
class Modelo {
  constructor(geo) {
    const g = geo['minecraft:geometry'][0];
    this.tw = g.description.texture_width; this.th = g.description.texture_height;
    this.ossos = []; this.indice = {};
    const crus = {}; for (const b of g.bones) crus[b.name] = b;
    const poe = b => {                                      // pai sempre antes do filho
      if (this.indice[b.name] !== undefined) return;
      if (b.parent && crus[b.parent]) poe(crus[b.parent]);
      const p = b.pivot || [0, 0, 0], r = b.rotation || [0, 0, 0];
      this.indice[b.name] = this.ossos.length;
      this.ossos.push({ nome: b.name, pai: b.parent && crus[b.parent] ? this.indice[b.parent] : -1,
        pivo: [-p[0], p[1], p[2]], rot: [-r[0], -r[1], r[2]], cubos: b.cubes || [], espelho: b.mirror });
    };
    g.bones.forEach(poe);
    this.malha();
  }
  malha() {
    const v = [];
    const lo = [1e9, 1e9, 1e9], hi = [-1e9, -1e9, -1e9];
    const rep = this.matrizes({});
    this.ossos.forEach((o, i) => {
      for (const c of o.cubos) {
        const inc = c.inflate || 0, og = c.origin, s = c.size;
        const a = [-(og[0] + s[0]) - inc, og[1] - inc, og[2] - inc], b = [-og[0] + inc, og[1] + s[1] + inc, og[2] + s[2] + inc];
        let M = null;
        if (c.rotation && c.rotation.some(x => Math.abs(x) > 1e-9)) {
          const p = c.pivot || [0, 0, 0];
          M = mOsso([-p[0], p[1], p[2]], -c.rotation[0], -c.rotation[1], c.rotation[2], [0, 0, 0], [1, 1, 1]);
        }
        let rets;
        if (Array.isArray(c.uv)) rets = uvCaixa(c.uv[0], c.uv[1], s, c.mirror !== undefined ? c.mirror : o.espelho);
        else { rets = {}; for (const k in (c.uv || {})) { const f = c.uv[k]; rets[k] = [f.uv[0], f.uv[1], f.uv[0] + f.uv_size[0], f.uv[1] + f.uv_size[1]]; } }
        const z = s.map(x => Math.abs(x) < 1e-6), pl = z[0] || z[1] || z[2];
        const sinal = (z[1] || z[2] ? 1 : 0) + (z[0] || z[2] ? 2 : 0) + (z[0] || z[1] ? 4 : 0);   // fixInvertedFlatCube do GeckoLib: o verso do plano tem a mesma luz
        for (const face of FACES) {
          const r = rets[face];
          if (!r || Math.abs(r[2] - r[0]) < 1e-6 || Math.abs(r[3] - r[1]) < 1e-6) continue;
          let n = NORMAL[face];
          if (M) n = [M[0] * n[0] + M[1] * n[1] + M[2] * n[2], M[4] * n[0] + M[5] * n[1] + M[6] * n[2], M[8] * n[0] + M[9] * n[1] + M[10] * n[2]];
          const q = [[0, 0], [1, 0], [1, 1], [0, 1]].map(([u, w]) => {
            let p = canto(face, a, b, u, w); if (M) p = mPonto(M, p);
            const m = mPonto(rep[i], p);
            for (let k = 0; k < 3; k++) { lo[k] = Math.min(lo[k], m[k]); hi[k] = Math.max(hi[k], m[k]); }
            return [...p, ...n, (r[0] + (r[2] - r[0]) * u) / this.tw, (r[1] + (r[3] - r[1]) * w) / this.th, i + 256 * sinal];
          });
          for (const k of [0, 1, 2, 0, 2, 3]) v.push(...q[k]);
        }
        o.plano = o.plano || pl;
      }
    });
    this.vertices = new Float32Array(v); this.nVert = v.length / 9; this.lo = lo; this.hi = hi;
  }
  /** pose: {osso: {r: [x,y,z], p: [x,y,z], s: [x,y,z]}} já no espaço do Blockbench. Devolve uma matriz por osso. */
  matrizes(pose) {
    const M = []; const zero = [0, 0, 0], um = [1, 1, 1];
    for (const o of this.ossos) {
      const q = pose[o.nome]; const r = q && q.r || zero, t = q && q.p || zero, s = q && q.s || um;
      const L = mOsso(o.pivo, o.rot[0] + r[0], o.rot[1] + r[1], o.rot[2] + r[2], t, s);
      M.push(o.pai < 0 ? L : mVezes(M[o.pai], L));
    }
    return M;
  }
}

// ------------------------------------------------------------------ clipes
const FUN = { sin: a => Math.sin(a * RAD), cos: a => Math.cos(a * RAD), abs: Math.abs, min: Math.min, max: Math.max, sqrt: Math.sqrt,
  pow: Math.pow, floor: Math.floor, ceil: Math.ceil, round: Math.round, mod: (a, b) => a % b, clamp: (v, a, b) => Math.max(a, Math.min(b, v)),
  lerp: (a, b, t) => a + (b - a) * t, exp: Math.exp, ln: Math.log, pi: Math.PI };
const guardadas = new Map();
/** Molang do clipe: só números, contas e math.*; nada além disso passa. */
function molang(e) {
  if (typeof e === 'number') return () => e;
  let f = guardadas.get(e); if (f) return f;
  const s = String(e).trim().toLowerCase().replace(/;$/, '').replace(/\bquery\./g, 'q.');
  const limpo = s.replace(/\bmath\.[a-z_]+/g, '').replace(/\bq\.(anim_time|life_time)\b/g, '');
  if (!/^[-+*/().,\d\s?:<>=!&|e]*$/.test(limpo)) throw new Error('Molang que não conheço: ' + e);
  f = new Function('math', 'q', 'return (' + s + ');').bind(null, FUN);
  const g = t => { const q = { anim_time: t, life_time: t }; return +f(q) || 0; };
  guardadas.set(e, g); return g;
}
function vetor(v) {
  if (v && typeof v === 'object' && !Array.isArray(v)) v = v.post !== undefined ? v.post : v.pre !== undefined ? v.pre : v.vector;
  if (v && typeof v === 'object' && !Array.isArray(v)) v = v.vector;
  if (!Array.isArray(v)) v = [v, v, v];
  return v.map(x => molang(typeof x === 'string' && x.trim() !== '' && !isNaN(x) ? +x : x));
}
/* As curvas prontas do GeckoLib que o esqueleto-mestre usa. */
const sen = u => 1 - Math.cos(u * Math.PI / 2), pot = n => u => u ** n, sai = f => u => 1 - f(1 - u), dois = f => u => u < .5 ? f(u * 2) / 2 : 1 - f((1 - u) * 2) / 2;
const PASSAGENS = { easeinsine: sen, easeoutsine: sai(sen), easeinoutsine: dois(sen), easeinquad: pot(2), easeoutquad: sai(pot(2)), easeinoutquad: dois(pot(2)), easeincubic: pot(3), easeoutcubic: sai(pot(3)), easeinoutcubic: dois(pot(3)), easeinquart: pot(4), easeoutquart: sai(pot(4)) };
class Canal {
  constructor(d) {
    this.t = []; this.v = []; this.m = [];
    if (typeof d !== 'object' || Array.isArray(d) || 'vector' in d || 'pre' in d || 'post' in d) { this.t.push(0); this.v.push(vetor(d)); this.m.push('linear'); return; }
    for (const k of Object.keys(d).sort((a, b) => a - b)) { this.t.push(+k); this.v.push(vetor(d[k])); this.m.push(d[k].easing || d[k].lerp_mode || 'linear'); }
  }
  em(t) {
    const T = this.t, n = T.length, V = this.v;
    const val = (i) => V[i].map(f => f(t));
    if (n === 1 || t <= T[0]) return val(0);
    if (t >= T[n - 1]) return val(n - 1);
    let a = 0, b = n - 1; while (b - a > 1) { const m = (a + b) >> 1; if (T[m] <= t) a = m; else b = m; }
    let f = (t - T[a]) / (T[b] - T[a] || 1); const A = val(a), B = val(b); if (PASSAGENS[this.m[b]]) f = PASSAGENS[this.m[b]](f);
    if (this.m[b] === 'catmullrom') {
      const P = a > 0 ? val(a - 1) : A, Q = b < n - 1 ? val(b + 1) : B;
      return A.map((p1, i) => 0.5 * (2 * p1 + (B[i] - P[i]) * f + (2 * P[i] - 5 * p1 + 4 * B[i] - Q[i]) * f * f + (3 * p1 - P[i] - 3 * B[i] + Q[i]) * f * f * f));
    }
    if (this.m[b] === 'step') return A;
    return A.map((x, i) => x + (B[i] - x) * f);
  }
}
class Clipe {
  constructor(nome, d) {
    this.nome = nome; this.laco = d.loop === true; this.segura = d.loop === 'hold_on_last_frame';
    this.duracao = +d.animation_length || 0; this.ossos = {};
    for (const o in d.bones || {}) { const c = d.bones[o], r = {}; for (const k of ['rotation', 'position', 'scale']) if (c[k] !== undefined) r[k] = new Canal(c[k]); this.ossos[o] = r; }
    if (!this.duracao) { let m = 0; for (const o in this.ossos) for (const k in this.ossos[o]) m = Math.max(m, ...this.ossos[o][k].t); this.duracao = m || 1; }
  }
  /** Pose no instante t (s), no espaço do Blockbench. */
  em(t) {
    if (this.laco) t = ((t % this.duracao) + this.duracao) % this.duracao; else t = Math.max(0, Math.min(this.duracao, t));
    const pose = {};
    for (const o in this.ossos) {
      const c = this.ossos[o];
      const r = c.rotation ? c.rotation.em(t) : [0, 0, 0], p = c.position ? c.position.em(t) : [0, 0, 0], s = c.scale ? c.scale.em(t) : [1, 1, 1];
      pose[o] = { r: [-r[0], -r[1], r[2]], p: [-p[0], p[1], p[2]], s };
    }
    return pose;
  }
}
function lerClipes(json, saida) {
  saida = saida || {};
  for (const n in json.animations) { const k = n.split('.').pop(); saida[k] = new Clipe(k, json.animations[n]); }
  return saida;
}
/** Soma por cima, como o controlador aditivo do GeckoLib. */
function somar(base, extra) {
  const r = Object.assign({}, base);
  for (const o in extra) {
    const a = r[o], b = extra[o];
    r[o] = a ? { r: a.r.map((x, i) => x + b.r[i]), p: a.p.map((x, i) => x + b.p[i]), s: a.s.map((x, i) => x * b.s[i]) } : b;
  }
  return r;
}

// ------------------------------------------------------------------ desenho
const VS = `#version 300 es
precision highp float; layout(location=0) in vec3 p; layout(location=1) in vec3 n; layout(location=2) in vec2 uv; layout(location=3) in float o;
uniform vec4 M[240]; uniform mat4 VP; uniform vec4 lugar; uniform float sombra; uniform vec3 sol; centroid out vec2 q; out float luz; out vec3 mundo; flat out int plano;
void main(){ int k=int(o+.5), f=k/256; plano=f; int i=(k-f*256)*3; vec4 a=M[i],b=M[i+1],c=M[i+2]; vec4 P=vec4(p,1.); vec3 w=vec3(dot(a,P),dot(b,P),dot(c,P));
 vec3 N=normalize(vec3(dot(a.xyz,n),dot(b.xyz,n),dot(c.xyz,n)));
 if((f&1)!=0) N.x=abs(N.x); if((f&2)!=0) N.y=abs(N.y); if((f&4)!=0) N.z=abs(N.z);
 float cs=cos(lugar.w), sn=sin(lugar.w); w=vec3(cs*w.x+sn*w.z,w.y,-sn*w.x+cs*w.z); N=vec3(cs*N.x+sn*N.z,N.y,-sn*N.x+cs*N.z);
 w+=lugar.xyz; vec3 A=normalize(vec3(.2,1.,-.7)), B=normalize(vec3(-.2,1.,.7));
 luz=min(1.,(max(0.,dot(A,N))+max(0.,dot(B,N)))*.6+.4);
 if(sombra>.5){ float h=max(w.y,0.); w=vec3(w.x+sol.x*h,.02,w.z+sol.z*h);} mundo=w; q=uv; gl_Position=VP*vec4(w,1.);} `;
const FS = `#version 300 es
precision highp float; centroid in vec2 q; in float luz; in vec3 mundo; flat in int plano; uniform sampler2D tex, brilho; uniform float sombra, temBrilho; uniform vec4 tinta; out vec4 c;
void main(){ if(plano!=0 && gl_FrontFacing) discard; vec4 t=texture(tex,q); if(t.a<.1) discard; if(sombra>.5){ c=vec4(0.,0.,0.,sombra-1.+.0); return;}
 vec3 k=t.rgb*luz; if(temBrilho>.5){ vec4 g=texture(brilho,q); k=mix(k,g.rgb,g.a);} k=mix(k,tinta.rgb,tinta.a); c=vec4(k,1.);} `;
const VC = `#version 300 es
precision highp float; layout(location=0) in vec3 p; uniform mat4 VP; out vec3 w; void main(){ w=p; gl_Position=VP*vec4(p,1.);} `;
const FC = `#version 300 es
precision highp float; in vec3 w; uniform vec3 chao, fundo, longe; uniform float anda, raio; uniform vec2 tela; out vec4 c;
void main(){ vec2 g=vec2(w.x, w.z-anda); vec2 k=floor(g/16.); float x=mod(k.x+k.y,2.); vec2 f=abs(fract(g/4.-.5)-.5)/fwidth(g/4.); float l=1.-min(min(f.x,f.y),1.);
 vec3 a=mix(chao,chao*.93,x); a=mix(a,a*.9,l*.55); float d=length(w.xz)/raio;
 vec3 f0=mix(fundo,longe,smoothstep(.4,1.,(gl_FragCoord.y-tela.x)/tela.y)); c=vec4(mix(a,f0,smoothstep(.45,1.,d)),1.);} `;
const VL = `#version 300 es
precision highp float; layout(location=0) in vec3 p; uniform mat4 VP; void main(){ gl_Position=VP*vec4(p,1.); gl_PointSize=5.;} `;
const FL = `#version 300 es
precision highp float; uniform vec4 cor; out vec4 c; void main(){ c=cor; } `;

/* O céu, quando tem: do chão para cima. */
const VF = `#version 300 es
precision highp float; layout(location=0) in vec3 p; out float y; void main(){ vec2 q=sign(p.xz); y=q.y*.5+.5; gl_Position=vec4(q,0.,1.);} `;
const FF = `#version 300 es
precision highp float; in float y; uniform vec3 ceu, fundo; out vec4 c; void main(){ c=vec4(mix(fundo,ceu,smoothstep(.4,1.,y)),1.);} `;

function mult4(a, b) { const r = new Float32Array(16); for (let i = 0; i < 4; i++) for (let j = 0; j < 4; j++) { let s = 0; for (let k = 0; k < 4; k++) s += a[k * 4 + j] * b[i * 4 + k]; r[i * 4 + j] = s; } return r; }
function perspectiva(fov, asp, n, f) { const t = 1 / Math.tan(fov / 2); return new Float32Array([t / asp, 0, 0, 0, 0, t, 0, 0, 0, 0, (f + n) / (n - f), -1, 0, 0, 2 * f * n / (n - f), 0]); }
function olharPara(e, a) {
  const z = norm([e[0] - a[0], e[1] - a[1], e[2] - a[2]]), x = norm(cruz([0, 1, 0], z)), y = cruz(z, x);
  return new Float32Array([x[0], y[0], z[0], 0, x[1], y[1], z[1], 0, x[2], y[2], z[2], 0, -dot(x, e), -dot(y, e), -dot(z, e), 1]);
}
const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
const cruz = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
const norm = a => { const l = Math.hypot(...a) || 1; return a.map(x => x / l); };

class Palco {
  constructor(tela, opc) {
    opc = opc || {};
    const gl = this.gl = tela.getContext('webgl2', { antialias: true, preserveDrawingBuffer: !!opc.guardar, stencil: true, alpha: false });
    if (!gl) throw new Error('sem WebGL2');
    this.tela = tela; this.fundo = opc.fundo || [0.93, 0.92, 0.89]; this.chao = opc.chao || [0.78, 0.82, 0.68];
    const prog = (a, b) => { const p = gl.createProgram(); for (const [t, s] of [[gl.VERTEX_SHADER, a], [gl.FRAGMENT_SHADER, b]]) { const h = gl.createShader(t); gl.shaderSource(h, s); gl.compileShader(h); if (!gl.getShaderParameter(h, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(h)); gl.attachShader(p, h); } gl.linkProgram(p); if (!gl.getProgramParameter(p, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(p)); const u = {}; const n = gl.getProgramParameter(p, gl.ACTIVE_UNIFORMS); for (let i = 0; i < n; i++) { const k = gl.getActiveUniform(p, i).name; u[k.replace('[0]', '')] = gl.getUniformLocation(p, k); } return { p, u }; };
    this.pM = prog(VS, FS); this.pC = prog(VC, FC); this.pL = prog(VL, FL); this.pF = prog(VF, FF);
    this.vaoC = gl.createVertexArray(); gl.bindVertexArray(this.vaoC); const R = 400;
    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-R, 0, -R, R, 0, -R, R, 0, R, -R, 0, -R, R, 0, R, -R, 0, R]), gl.STATIC_DRAW);
    gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 3, gl.FLOAT, false, 0, 0);
    this.vaoL = gl.createVertexArray(); gl.bindVertexArray(this.vaoL); this.bufL = gl.createBuffer(); gl.bindBuffer(gl.ARRAY_BUFFER, this.bufL); gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 3, gl.FLOAT, false, 0, 0);
    this.camera = { giro: 35, sobe: 12, dist: 90, alvo: [0, 12, 0], fov: 28 };
  }
  textura(img) {
    const gl = this.gl, t = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, t); gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, false);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, img);
    for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, gl.NEAREST], [gl.TEXTURE_MAG_FILTER, gl.NEAREST], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, k, v);
    return t;
  }
  /** Põe o modelo na placa de vídeo. */
  ator(modelo, img, brilho) {
    const gl = this.gl, vao = gl.createVertexArray(); gl.bindVertexArray(vao); const buf = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, buf); gl.bufferData(gl.ARRAY_BUFFER, modelo.vertices, gl.STATIC_DRAW);
    [[0, 3, 0], [1, 3, 12], [2, 2, 24], [3, 1, 32]].forEach(([i, n, o]) => { gl.enableVertexAttribArray(i); gl.vertexAttribPointer(i, n, gl.FLOAT, false, 36, o); });
    return { modelo, vao, buf, tex: this.textura(img), brilho: brilho ? this.textura(brilho) : null, lugar: [0, 0, 0], giro: 0, tinta: [0, 0, 0, 0], escala: 1 };
  }
  soltar(a) { const gl = this.gl; gl.deleteVertexArray(a.vao); gl.deleteBuffer(a.buf); gl.deleteTexture(a.tex); if (a.brilho) gl.deleteTexture(a.brilho); }
  /** ret = [x, y, largura, altura]: desenha só num pedaço da tela (y a partir de baixo), para uma tela servir a vários quadros. */
  comecar(anda, semChao, ret) {
    const gl = this.gl, c = this.camera, [X, Y, W, H] = ret || [0, 0, this.tela.width, this.tela.height]; gl.viewport(X, Y, W, H);
    if (ret) { gl.enable(gl.SCISSOR_TEST); gl.scissor(X, Y, W, H); } else gl.disable(gl.SCISSOR_TEST);
    gl.clearColor(...this.fundo, 1); gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT | gl.STENCIL_BUFFER_BIT); gl.disable(gl.DEPTH_TEST); gl.disable(gl.BLEND);
    if (this.ceu) { gl.useProgram(this.pF.p); gl.uniform3fv(this.pF.u.ceu, this.ceu); gl.uniform3fv(this.pF.u.fundo, this.fundo); gl.bindVertexArray(this.vaoC); gl.drawArrays(gl.TRIANGLES, 0, 6); gl.clear(gl.DEPTH_BUFFER_BIT); }
    gl.enable(gl.DEPTH_TEST);
    const g = c.giro * RAD, s = c.sobe * RAD;                       // giro 0 = de frente (a frente do bicho é -z)
    const e = [c.alvo[0] + Math.sin(g) * Math.cos(s) * c.dist, c.alvo[1] + Math.sin(s) * c.dist, c.alvo[2] - Math.cos(g) * Math.cos(s) * c.dist];
    this.VP = mult4(perspectiva(c.fov * RAD, W / H, 2, 1500), olharPara(e, c.alvo));
    if (!semChao) { gl.useProgram(this.pC.p); gl.uniformMatrix4fv(this.pC.u.VP, false, this.VP); gl.uniform3fv(this.pC.u.chao, this.chao); gl.uniform3fv(this.pC.u.fundo, this.fundo); gl.uniform3fv(this.pC.u.longe, this.ceu || this.fundo); gl.uniform2f(this.pC.u.tela, Y, H); gl.uniform1f(this.pC.u.anda, anda || 0); gl.uniform1f(this.pC.u.raio, Math.max(60, c.dist * 1.1)); gl.bindVertexArray(this.vaoC); gl.drawArrays(gl.TRIANGLES, 0, 6); }
  }
  desenhar(ator, matrizes, opc) {
    opc = opc || {};
    const gl = this.gl, { p, u } = this.pM; gl.useProgram(p); const f = new Float32Array(240 * 4); const k = ator.escala;
    matrizes.forEach((m, i) => { for (let j = 0; j < 12; j++) f[i * 12 + j] = m[j] * k; });
    gl.uniform4fv(u.M, f.subarray(0, matrizes.length * 12)); gl.uniformMatrix4fv(u.VP, false, this.VP); gl.uniform4f(u.lugar, ...ator.lugar, ator.giro * RAD); gl.uniform3f(u.sol, 0.25, 0, 0.18);
    gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, ator.tex); gl.uniform1i(u.tex, 0);
    gl.activeTexture(gl.TEXTURE1); gl.bindTexture(gl.TEXTURE_2D, ator.brilho || ator.tex); gl.uniform1i(u.brilho, 1); gl.uniform1f(u.temBrilho, ator.brilho ? 1 : 0);
    gl.bindVertexArray(ator.vao); gl.uniform4fv(u.tinta, ator.tinta);
    if (!opc.semSombra) {                                          // sombra achatada no chão, uma vez só por ponto
      gl.uniform1f(u.sombra, 1.26); gl.enable(gl.BLEND); gl.blendFunc(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA); gl.enable(gl.STENCIL_TEST); gl.stencilFunc(gl.EQUAL, 0, 255); gl.stencilOp(gl.KEEP, gl.KEEP, gl.INCR); gl.depthMask(false);
      gl.drawArrays(gl.TRIANGLES, 0, ator.modelo.nVert); gl.depthMask(true); gl.disable(gl.STENCIL_TEST); gl.disable(gl.BLEND);
    }
    if (opc.transparente) { gl.enable(gl.BLEND); gl.blendFunc(gl.CONSTANT_ALPHA, gl.ONE_MINUS_CONSTANT_ALPHA); gl.blendColor(0, 0, 0, opc.transparente); }
    gl.uniform1f(u.sombra, 0); gl.drawArrays(gl.TRIANGLES, 0, ator.modelo.nVert); gl.disable(gl.BLEND);
  }
  linha(pontos, cor, bolas) {
    const gl = this.gl; gl.useProgram(this.pL.p); gl.uniformMatrix4fv(this.pL.u.VP, false, this.VP); gl.uniform4fv(this.pL.u.cor, cor); gl.bindVertexArray(this.vaoL); gl.bindBuffer(gl.ARRAY_BUFFER, this.bufL);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(pontos.flat()), gl.DYNAMIC_DRAW); gl.disable(gl.DEPTH_TEST); gl.drawArrays(gl.LINE_STRIP, 0, pontos.length); if (bolas) gl.drawArrays(gl.POINTS, 0, pontos.length); gl.enable(gl.DEPTH_TEST);
  }
}
casa.Estudio = { Modelo, Clipe, Canal, Palco, lerClipes, somar, mPonto, mVezes, mOsso, mIdent };
})(typeof window !== 'undefined' ? window : globalThis);
