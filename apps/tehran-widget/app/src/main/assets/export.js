(async () => {
  await load();
  cv.width = 600; cv.height = 200;
  g.setTransform(2 / 3, 0, 0, 2 / 3, 0, 0);
  Object.assign(S, T);
  makeCloud(Math.round((S.dark * .7 + (1 - S.day) * .3) * 20) / 20);
  const text = (id) => document.getElementById(id).textContent;
  const out = [];
  for (let i = 0; i < __COUNT__; i++) {
    draw(20 + i * .125);
    g.save();
    g.globalCompositeOperation = 'source-over';
    g.fillStyle = '#fff'; g.shadowColor = 'rgba(0,0,0,.75)'; g.shadowBlur = 6;
    g.textBaseline = 'top';
    g.font = '300 117px Roboto, sans-serif'; g.fillText(text('temp'), 63, 42);
    g.textAlign = 'right';
    g.font = '500 50px Roboto, sans-serif'; g.fillText('Tehran', 837, 45);
    g.font = '31px Roboto, sans-serif'; g.fillText(text('desc'), 837, 108); g.fillText(text('hl'), 837, 154);
    g.restore();
    out.push(cv.toDataURL('image/png'));
  }
  Android.frames(JSON.stringify(out));
})();
