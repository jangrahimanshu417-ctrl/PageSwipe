import React, { useRef } from 'react';
import { Download, Award, Sparkles, BookMarked, Flame } from 'lucide-react';

export default function ReadingDnaView({ dna, ratedBooks, initials = 'HJ', onExportPng }) {
  const canvasRef = useRef(null);

  const traits = [
    { key: 'pacing', label: 'Breakneck Pacing', val: dna.pacing },
    { key: 'twists', label: 'Plot Twists', val: dna.twists },
    { key: 'cognition', label: 'Deep Cognition', val: dna.cognition },
    { key: 'warmth', label: 'Found Warmth', val: dna.warmth },
    { key: 'concise', label: 'Tight Runtime', val: dna.concise }
  ];

  // Determine Archetype from top traits
  const sortedTraits = [...traits].sort((a, b) => b.val - a.val);
  const archetype =
    sortedTraits[0].key === 'twists' || sortedTraits[0].key === 'pacing'
      ? 'The Midnight Thrill-Seeker'
      : sortedTraits[0].key === 'cognition'
      ? 'The Philosopher Strategist'
      : 'The Hearthside Story-Collector';

  // Generate high-res Vintage Brass & Vellum Ex-Libris PNG via HTML5 Canvas
  const handleDownloadBookplate = () => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const W = 900;
    const H = 1200;
    canvas.width = W;
    canvas.height = H;

    // Deep burgundy cloth outer border
    ctx.fillStyle = '#3B151B';
    ctx.fillRect(0, 0, W, H);

    // Cream vellum inner plate
    ctx.fillStyle = '#F7F2E7';
    ctx.fillRect(48, 48, W - 96, H - 96);

    // Double brass filigree frame
    ctx.strokeStyle = '#B59024';
    ctx.lineWidth = 6;
    ctx.strokeRect(72, 72, W - 144, H - 144);
    ctx.lineWidth = 2;
    ctx.strokeRect(86, 86, W - 172, H - 172);

    // Header: EX LIBRIS
    ctx.fillStyle = '#4A1D24';
    ctx.font = 'bold 54px Georgia, serif';
    ctx.textAlign = 'center';
    ctx.fillText('EX LIBRIS', W / 2, 185);

    ctx.fillStyle = '#8C6D16';
    ctx.font = '600 20px sans-serif';
    ctx.fillText('PAGESWIPE COLLECTOR ARCHIVE • EDITION MMXXVI', W / 2, 225);

    // Brass Crest Circle with Monogram
    ctx.beginPath();
    ctx.arc(W / 2, 370, 92, 0, Math.PI * 2);
    ctx.fillStyle = '#4A1D24';
    ctx.fill();
    ctx.lineWidth = 5;
    ctx.strokeStyle = '#D4AF37';
    ctx.stroke();

    ctx.fillStyle = '#F5E09B';
    ctx.font = 'bold 64px Georgia, serif';
    ctx.fillText(initials.toUpperCase(), W / 2, 392);

    // Archetype Title
    ctx.fillStyle = '#241C14';
    ctx.font = 'italic bold 40px Georgia, serif';
    ctx.fillText(`“${archetype}”`, W / 2, 535);

    // Divider
    ctx.strokeStyle = '#B59024';
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.moveTo(220, 570);
    ctx.lineTo(W - 220, 570);
    ctx.stroke();

    // Top 3 DNA Traits
    ctx.fillStyle = '#5C232C';
    ctx.font = 'bold 22px sans-serif';
    ctx.fillText('SIGNATURE READING DNA', W / 2, 625);

    sortedTraits.slice(0, 3).forEach((t, idx) => {
      const y = 685 + idx * 68;
      ctx.fillStyle = '#241C14';
      ctx.font = 'bold 28px Georgia, serif';
      ctx.fillText(`${t.label} — ${t.val}%`, W / 2, y);
    });

    // Footer Stats
    ctx.fillStyle = '#3D3124';
    ctx.font = '22px Georgia, serif';
    ctx.fillText(
      `${ratedBooks.length} Curated Volumes Logged • Built for Foldable Reading`,
      W / 2,
      975
    );

    ctx.fillStyle = '#8C6D16';
    ctx.font = 'bold 18px sans-serif';
    ctx.fillText('VERIFIED BY PAGESWIPE', W / 2, 1055);

    const dataUrl = canvas.toDataURL('image/png');
    const a = document.createElement('a');
    a.href = dataUrl;
    a.download = `ExLibris-${initials}-PageSwipe.png`;
    a.click();
    if (onExportPng) onExportPng();
  };

  // Radar Polygon coordinates (5 axes)
  const cx = 130;
  const cy = 130;
  const maxR = 92;
  const points = traits
    .map((t, i) => {
      const angle = (Math.PI * 2 * i) / traits.length - Math.PI / 2;
      const r = (t.val / 100) * maxR;
      return `${cx + r * Math.cos(angle)},${cy + r * Math.sin(angle)}`;
    })
    .join(' ');

  // Group Loved/Liked books by Month for 3D Spine Streak Shelf
  const positiveBooks = ratedBooks.filter(
    (b) => b.rating?.status === 'loved' || b.rating?.status === 'liked'
  );
  const groupedByMonth = positiveBooks.reduce((acc, b) => {
    const m = b.monthRead || 'Recent';
    if (!acc[m]) acc[m] = [];
    acc[m].push(b);
    return acc;
  }, {});

  return (
    <div className="max-w-4xl mx-auto space-y-5 pb-8">
      <canvas ref={canvasRef} className="hidden" />

      {/* Top Grid: Radar Telemetry + Vintage Ex-Libris Bookplate */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {/* Reading DNA Radar Card */}
        <div className="vellum-paper rounded-2xl p-5 border border-[#B59024]/60 shadow-xl">
          <div className="flex items-center justify-between mb-2">
            <span className="text-[11px] font-bold uppercase tracking-[0.2em] text-[#5C232C] flex items-center gap-1.5">
              <Sparkles className="w-3.5 h-3.5 text-[#B59024]" /> Calibrated Reading DNA
            </span>
            <span className="text-xs font-semibold text-amber-950/75">
              {ratedBooks.length} signals
            </span>
          </div>
          <h3 className="font-serif text-xl font-bold text-vellum-900 mb-3">{archetype}</h3>

          <div className="flex items-center justify-center my-2">
            <svg width="260" height="260" viewBox="0 0 260 260">
              {[0.33, 0.66, 1].map((scale, idx) => (
                <polygon
                  key={idx}
                  points={traits
                    .map((_, i) => {
                      const angle = (Math.PI * 2 * i) / traits.length - Math.PI / 2;
                      const r = maxR * scale;
                      return `${cx + r * Math.cos(angle)},${cy + r * Math.sin(angle)}`;
                    })
                    .join(' ')}
                  fill="none"
                  stroke="#B59024"
                  strokeOpacity="0.3"
                  strokeWidth="1"
                />
              ))}
              {traits.map((t, i) => {
                const angle = (Math.PI * 2 * i) / traits.length - Math.PI / 2;
                const lx = cx + (maxR + 18) * Math.cos(angle);
                const ly = cy + (maxR + 18) * Math.sin(angle);
                return (
                  <g key={t.key}>
                    <line
                      x1={cx}
                      y1={cy}
                      x2={cx + maxR * Math.cos(angle)}
                      y2={cy + maxR * Math.sin(angle)}
                      stroke="#8C6D16"
                      strokeOpacity="0.25"
                    />
                    <text
                      x={lx}
                      y={ly}
                      textAnchor="middle"
                      dominantBaseline="middle"
                      className="text-[9px] font-bold fill-[#3D3124]"
                    >
                      {t.label.split(' ')[0]}
                    </text>
                  </g>
                );
              })}
              <polygon
                points={points}
                fill="rgba(74, 29, 36, 0.32)"
                stroke="#4A1D24"
                strokeWidth="2.5"
              />
            </svg>
          </div>

          <div className="space-y-1.5 mt-2">
            {traits.map((t) => (
              <div key={t.key} className="flex items-center gap-2 text-xs">
                <span className="w-32 font-semibold text-vellum-800 truncate">{t.label}</span>
                <div className="flex-1 h-2 bg-amber-900/15 rounded-full overflow-hidden">
                  <div
                    className="h-full bg-gradient-to-r from-[#4A1D24] to-[#B59024]"
                    style={{ width: `${t.val}%` }}
                  />
                </div>
                <span className="w-9 text-right font-bold text-vellum-900">{t.val}%</span>
              </div>
            ))}
          </div>
        </div>

        {/* Custom Ex-Libris Bookplate Preview & Export */}
        <div className="bg-[#3B151B] cloth-texture rounded-2xl p-4 border-2 border-[#D4AF37]/70 shadow-xl flex flex-col justify-between">
          <div className="vellum-paper rounded-xl p-5 border-2 border-[#B59024] text-center flex-1 flex flex-col justify-between">
            <div>
              <p className="font-serif text-2xl font-extrabold tracking-[0.22em] text-[#4A1D24]">
                EX LIBRIS
              </p>
              <p className="text-[9px] uppercase tracking-[0.24em] text-[#8C6D16] font-bold mt-0.5">
                Collector’s Persona Plate
              </p>

              <div className="w-16 h-16 mx-auto my-3 rounded-full bg-[#4A1D24] border-2 border-[#D4AF37] flex items-center justify-center shadow-inner">
                <span className="font-serif text-2xl font-bold gold-foil-text">{initials}</span>
              </div>

              <p className="font-serif italic text-base font-bold text-vellum-900">
                “{archetype}”
              </p>
            </div>

            <div className="my-3 py-2.5 border-y border-amber-900/20 space-y-1">
              {sortedTraits.slice(0, 3).map((t) => (
                <div key={t.key} className="text-xs font-semibold text-vellum-800">
                  {t.label}: <span className="text-[#4A1D24] font-bold">{t.val}%</span>
                </div>
              ))}
            </div>

            <button
              onClick={handleDownloadBookplate}
              className="w-full py-2.5 px-4 rounded-xl bg-[#4A1D24] hover:bg-[#5E252E] text-[#F5E09B] font-semibold text-xs flex items-center justify-center gap-2 border border-[#D4AF37]/60 shadow-md active:scale-98 transition"
            >
              <Download className="w-4 h-4 text-[#D4AF37]" />
              Export Shareable Ex-Libris PNG
            </button>
          </div>
        </div>
      </div>

      {/* Visual Bookshelf: Miniature 3D Spines Stacked by Month */}
      <div className="vellum-paper rounded-2xl p-5 border border-[#B59024]/60 shadow-xl">
        <div className="flex items-center justify-between mb-4">
          <div>
            <h3 className="font-serif text-lg font-bold text-vellum-900 flex items-center gap-2">
              <BookMarked className="w-5 h-5 text-[#4A1D24]" /> Collector’s 3D Spine Shelf
            </h3>
            <p className="text-xs text-amber-950/75">
              Every Loved & Liked volume bound in miniature cloth spines by month
            </p>
          </div>
          <div className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#4A1D24] text-[#F5E09B] text-xs font-bold">
            <Flame className="w-3.5 h-3.5 text-[#D4AF37]" /> {positiveBooks.length} Volumes
          </div>
        </div>

        {Object.keys(groupedByMonth).length === 0 ? (
          <p className="text-xs text-amber-900/70 italic py-6 text-center">
            Rate books as Liked or Loved It in the deck to populate your clothbound shelf.
          </p>
        ) : (
          <div className="space-y-5">
            {Object.entries(groupedByMonth).map(([month, list]) => (
              <div key={month}>
                <div className="text-[11px] font-bold uppercase tracking-widest text-[#8C6D16] mb-2">
                  {month} ({list.length})
                </div>
                <div className="flex items-end gap-2 overflow-x-auto pb-3 pt-2 px-3 bg-gradient-to-b from-amber-950/10 to-amber-950/20 rounded-xl border-b-8 border-[#4A2E1B]">
                  {list.map((b) => {
                    const widthPx = Math.max(30, Math.min(48, Math.round((b.pages || 300) / 10)));
                    const heightPx = Math.max(128, Math.min(162, 120 + (b.cognition || 70) / 3));
                    return (
                      <div
                        key={b.id}
                        style={{
                          width: `${widthPx}px`,
                          height: `${heightPx}px`,
                          backgroundColor: b.coverColor || '#4A1D24'
                        }}
                        className="shrink-0 rounded-t-sm cloth-texture border-x border-t border-[#D4AF37]/50 shadow-lg flex flex-col items-center justify-between py-2 px-1 text-center relative group"
                        title={`${b.title} (${b.pages} pp.)`}
                      >
                        <div className="w-full h-[2px] bg-[#D4AF37]/70" />
                        <span
                          className="text-[9px] font-serif font-bold text-[#F5E09B] leading-tight overflow-hidden"
                          style={{
                            writingMode: 'vertical-rl',
                            textOrientation: 'mixed',
                            maxHeight: `${heightPx - 36}px`
                          }}
                        >
                          {b.title}
                        </span>
                        <div className="w-full h-[2px] bg-[#D4AF37]/70" />
                      </div>
                    );
                  })}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
