// Cocórak v20 — roda por ÚLTIMO na união: cubo com o mesmo nome de um osso (cabeca, coxa_d, pe_d...) ganha "_peca".
// A animação acha os ossos pelo nome; nome repetido trava as ferramentas de quadro-chave do Blockbench.
window.PARTE_nomes = () => {
  const ossos = new Set(Group.all.map(g => g.name));
  let n = 0;
  Cube.all.forEach(c => { if (ossos.has(c.name)) { c.name = c.name + "_peca"; n++; } });
  return n;
};
"ok";
