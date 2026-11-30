import React, { useState, useEffect } from 'react';
import {
  RotateCw,
  Heart,
  ThumbsUp,
  Bookmark,
  Snail,
  PauseCircle,
  Sparkles,
  CheckCircle2,
  AlertTriangle,
  BookOpen,
  Layers
} from 'lucide-react';

export default function BookCard({
  book,
  matchScore,
  isUnfolded,
  seriesBadge,
  onRate,
  onWant,
  isWanted
}) {
  const [flipped, setFlipped] = useState(false);
  const [tilt, setTilt] = useState({ x: 0, y: 0 });
  const [imgError, setImgError] = useState(false);
  const [showDnfSlider, setShowDnfSlider] = useState(false);
  const [dnfPercent, setDnfPercent] = useState(35);

  useEffect(() => {
    setFlipped(false);
    setImgError(false);
    setShowDnfSlider(false);
    setDnfPercent(35);
  }, [book?.id]);

  // Subtle gyroscope / device orientation foil sheen on Android
  useEffect(() => {
    const handleOrientation = (e) => {
      if (e.gamma == null || e.beta == null) return;
      const x = Math.max(-15, Math.min(15, e.gamma / 3));
      const y = Math.max(-15, Math.min(15, (e.beta - 45) / 3));
      setTilt({ x, y });
    };
    window.addEventListener('deviceorientation', handleOrientation);
    return () => window.removeEventListener('deviceorientation', handleOrientation);
  }, []);

  if (!book) return null;

  // Proportional page-edge thickness (8px to 26px)
  const edgeThickness = Math.max(8, Math.min(26, Math.round((book.pages || 300) / 22)));
  const estHours = ((book.pages || 300) / 50).toFixed(1);

  const handlePointerMove = (e) => {
    const rect = e.currentTarget.getBoundingClientRect();
    const nx = ((e.clientX - rect.left) / rect.width - 0.5) * 20;
    const ny = ((e.clientY - rect.top) / rect.height - 0.5) * -20;
    setTilt({ x: nx, y: ny });
  };

  const resetTilt = () => setTilt({ x: 0, y: 0 });

  const Cover3D = (
    <div
      className="relative mx-auto select-none cursor-pointer perspective-1400"
      style={{ width: isUnfolded ? '245px' : '215px', height: isUnfolded ? '355px' : '310px' }}
      onClick={() => setFlipped((f) => !f)}
      onPointerMove={handlePointerMove}
      onPointerLeave={resetTilt}
    >
      <div
        className={`relative w-full h-full transition-transform duration-700 preserve-3d ${
          flipped ? 'rotate-y-180' : ''
        }`}
        style={{
          transform: flipped
            ? 'rotateY(180deg)'
            : `rotateY(${tilt.x}deg) rotateX(${tilt.y}deg)`
        }}
      >
        {/* FRONT HARDCOVER */}
        <div
          className="absolute inset-0 rounded-r-xl rounded-l-sm backface-hidden cloth-texture overflow-hidden border border-[#D4AF37]/50 shadow-[0_22px_38px_rgba(0,0,0,0.55)] flex flex-col justify-between"
          style={{ backgroundColor: book.coverColor || '#4A1D24' }}
        >
          {/* Spine crease */}
          <div
            className="absolute left-0 top-0 bottom-0 w-4 z-20"
            style={{
              background:
                'linear-gradient(90deg, rgba(0,0,0,0.55) 0%, rgba(255,255,255,0.18) 45%, rgba(0,0,0,0.4) 85%, transparent 100%)'
            }}
          />

          {/* Woven Silk Ribbon Bookmark with Match % */}
          <div className="absolute right-4 -top-1 z-30 flex flex-col items-center drop-shadow-md">
            <div className="bg-gradient-to-b from-[#9E1B32] to-[#6E1020] text-[#F7E7B4] px-2.5 pt-2.5 pb-2 text-[11px] font-bold tracking-wider border-x border-[#D4AF37]/40">
              {matchScore}%
            </div>
            <div
              className="w-0 h-0 border-l-[19px] border-l-transparent border-r-[19px] border-r-transparent border-t-[10px] border-t-[#6E1020]"
            />
          </div>

          {/* Dynamic Foil Sheen Overlay */}
          <div
            className="pointer-events-none absolute inset-0 z-20 opacity-45 mix-blend-overlay transition-opacity"
            style={{
              background: `linear-gradient(${125 + tilt.x * 3}deg, transparent 25%, rgba(255, 232, 163, 0.75) 50%, transparent 75%)`
            }}
          />

          {/* Cover Art or Embossed Cloth Hardcover Fallback */}
          {book.coverUrl && !imgError ? (
            <div className="relative w-full h-full">
              <img
                src={book.coverUrl}
                alt={book.title}
                onError={() => setImgError(true)}
                className="w-full h-full object-cover"
              />
              <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-black/90 via-black/45 to-transparent p-3.5 pl-6">
                <p className="text-[10px] uppercase tracking-[0.2em] text-[#E5C675] font-semibold">
                  {book.genre}
                </p>
                <h3 className="font-serif text-base font-bold text-vellum-50 leading-tight line-clamp-2">
                  {book.title}
                </h3>
              </div>
            </div>
          ) : (
            <div className="relative z-10 h-full p-5 pl-7 flex flex-col justify-between border-[1.5px] border-[#D4AF37]/45 m-2.5 rounded-r-lg">
              <div className="text-[10px] uppercase tracking-[0.25em] text-[#E5C675]/90 font-semibold">
                {book.genre}
              </div>
              <div className="my-auto">
                <div className="w-8 h-[1px] bg-[#D4AF37]/60 mb-3" />
                <h3 className="font-serif text-xl font-bold gold-foil-text leading-snug">
                  {book.title}
                </h3>
                <p className="text-xs text-vellum-200/85 mt-2 font-medium tracking-wide">
                  {book.author}
                </p>
              </div>
              <div className="flex items-center justify-between text-[10px] text-[#E5C675]/80 border-t border-[#D4AF37]/25 pt-2">
                <span>{book.pages} PP.</span>
                <span>COLLECTOR EDITION</span>
              </div>
            </div>
          )}

          {/* Tap to flip hint */}
          <div className="absolute bottom-2.5 right-2.5 z-30 bg-black/65 backdrop-blur-sm text-[#F5E09B] px-2 py-1 rounded-full text-[10px] flex items-center gap-1 border border-[#D4AF37]/40">
            <RotateCw className="w-3 h-3" /> Flip Page 1
          </div>

          {/* Proportional 3D Page-Edge Thickness on Right */}
          <div
            className="book-page-edges absolute top-1.5 bottom-1.5 right-0 rounded-r-sm border-l border-amber-900/30"
            style={{ width: `${Math.max(4, edgeThickness / 3)}px` }}
          />
        </div>

        {/* BACK COVER & FIRST PAGE HOOK (180deg Flipped) */}
        <div
          className="absolute inset-0 rounded-l-xl rounded-r-sm backface-hidden rotate-y-180 vellum-paper border-2 border-[#B59024]/70 p-4 flex flex-col justify-between shadow-2xl text-vellum-900"
        >
          <div>
            <div className="flex items-center justify-between border-b border-amber-900/20 pb-1.5 mb-2">
              <span className="text-[10px] font-bold uppercase tracking-[0.18em] text-[#5C232C]">
                Back Cover & Opening Hook
              </span>
              <span className="text-[10px] font-semibold text-amber-900/70">
                ~{estHours} hrs
              </span>
            </div>
            <p className="text-[11px] leading-relaxed text-vellum-800 italic mb-2.5">
              {book.backBlurb}
            </p>
            <div className="bg-amber-950/[0.06] border-l-2 border-[#8C6D16] p-2.5 rounded-r">
              <p className="text-[9px] uppercase tracking-widest font-bold text-[#8C6D16] mb-1">
                Page 1 — Prose Voice Sample
              </p>
              <p className="font-serif text-[11.5px] leading-snug text-vellum-900 line-clamp-5">
                “{book.firstSentence}”
              </p>
            </div>
          </div>

          <div className="flex items-center justify-between text-[10px] text-amber-950/75 pt-2 border-t border-amber-900/15">
            <span>{book.pages} pages • {book.pacing}</span>
            <span className="inline-flex items-center gap-1 font-semibold text-[#5C232C]">
              <RotateCw className="w-3 h-3" /> Front Cover
            </span>
          </div>
        </div>
      </div>
    </div>
  );

  const DetailsPage = (
    <div className="flex flex-col justify-between h-full">
      <div>
        {/* Series & Metadata Badges */}
        <div className="flex flex-wrap items-center gap-1.5 mb-2">
          {seriesBadge && (
            <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[10px] font-bold bg-[#4A1D24] text-[#F5E09B] border border-[#D4AF37]/50">
              <Layers className="w-3 h-3" /> {seriesBadge}
            </span>
          )}
          <span className="px-2 py-0.5 rounded-full text-[10px] font-semibold bg-amber-900/10 text-vellum-800 border border-amber-900/20">
            {book.pages} pp • ~{estHours}h
          </span>
          <span className="px-2 py-0.5 rounded-full text-[10px] font-semibold bg-emerald-900/10 text-emerald-950 border border-emerald-900/20">
            {book.pacing} Pace
          </span>
        </div>

        <h2 className="font-serif text-xl sm:text-2xl font-bold text-vellum-900 leading-tight">
          {book.title}
        </h2>
        <p className="text-xs font-medium text-amber-950/75 mb-2.5">
          by <span className="font-semibold text-vellum-900">{book.author}</span>
          {book.series ? ` • ${book.series} #${book.seriesNumber}` : ''}
        </p>

        {/* Spoiler-Free Synopsis with Drop-Cap */}
        <p className="drop-cap text-xs sm:text-[13px] leading-relaxed text-vellum-800 mb-3">
          {book.synopsis}
        </p>

        {/* Pacing & DNA Telemetry Bars */}
        <div className="grid grid-cols-3 gap-2 mb-3 bg-amber-950/[0.04] p-2 rounded-lg border border-amber-900/15">
          <div>
            <div className="flex justify-between text-[10px] font-semibold text-vellum-800 mb-0.5">
              <span>Cognition</span>
              <span>{book.cognition}%</span>
            </div>
            <div className="h-1.5 bg-amber-900/15 rounded-full overflow-hidden">
              <div className="h-full bg-[#1A273B]" style={{ width: `${book.cognition}%` }} />
            </div>
          </div>
          <div>
            <div className="flex justify-between text-[10px] font-semibold text-vellum-800 mb-0.5">
              <span>Twists</span>
              <span>{book.twists}%</span>
            </div>
            <div className="h-1.5 bg-amber-900/15 rounded-full overflow-hidden">
              <div className="h-full bg-[#4A1D24]" style={{ width: `${book.twists}%` }} />
            </div>
          </div>
          <div>
            <div className="flex justify-between text-[10px] font-semibold text-vellum-800 mb-0.5">
              <span>Warmth</span>
              <span>{book.warmth}%</span>
            </div>
            <div className="h-1.5 bg-amber-900/15 rounded-full overflow-hidden">
              <div className="h-full bg-[#1B3B2B]" style={{ width: `${book.warmth}%` }} />
            </div>
          </div>
        </div>

        {/* Why You'll Love / Might Skip Split Callout */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 mb-3">
          <div className="bg-emerald-950/[0.06] border border-emerald-800/25 rounded-lg p-2">
            <div className="flex items-center gap-1 text-[10px] font-bold uppercase tracking-wider text-emerald-900 mb-0.5">
              <CheckCircle2 className="w-3 h-3 shrink-0" /> Why You’ll Love It
            </div>
            <p className="text-[11px] leading-snug text-emerald-950">{book.greenFlag}</p>
          </div>
          <div className="bg-amber-950/[0.06] border border-amber-800/25 rounded-lg p-2">
            <div className="flex items-center gap-1 text-[10px] font-bold uppercase tracking-wider text-amber-900 mb-0.5">
              <AlertTriangle className="w-3 h-3 shrink-0" /> Might Skip If
            </div>
            <p className="text-[11px] leading-snug text-amber-950">{book.redFlag}</p>
          </div>
        </div>
      </div>

      {/* DNF Stopped Midway Drawer */}
      {showDnfSlider ? (
        <div className="bg-amber-950/10 border border-amber-900/25 rounded-xl p-2.5 mb-1">
          <div className="flex items-center justify-between text-xs font-semibold text-vellum-900 mb-1">
            <span>Stopped Midway at {dnfPercent}%</span>
            <span className="text-[10px] text-amber-900">
              {dnfPercent < 35 ? 'Penalizes slow openings heavily' : 'Logged as late DNF'}
            </span>
          </div>
          <input
            type="range"
            min="5"
            max="90"
            step="5"
            value={dnfPercent}
            onChange={(e) => setDnfPercent(Number(e.target.value))}
            className="w-full accent-[#4A1D24] mb-2"
          />
          <div className="flex gap-2">
            <button
              onClick={() => {
                onRate(book.id, 'dnf', dnfPercent);
                setShowDnfSlider(false);
              }}
              className="flex-1 py-1.5 rounded-lg bg-[#4A1D24] text-vellum-50 text-xs font-semibold"
            >
              Log DNF @ {dnfPercent}%
            </button>
            <button
              onClick={() => setShowDnfSlider(false)}
              className="px-3 py-1.5 rounded-lg border border-amber-900/30 text-xs font-medium"
            >
              Cancel
            </button>
          </div>
        </div>
      ) : (
        /* Quick Action Stamps */
        <div className="grid grid-cols-5 gap-1.5 pt-1 border-t border-amber-900/15">
          <button
            onClick={() => onRate(book.id, 'slow', 20)}
            className="flex flex-col items-center justify-center py-2 px-1 rounded-xl bg-stone-200/80 hover:bg-stone-300 text-stone-800 active:scale-95 transition"
            title="Too Slow"
          >
            <Snail className="w-4 h-4 mb-0.5 text-stone-700" />
            <span className="text-[10px] font-bold">Too Slow</span>
          </button>

          <button
            onClick={() => setShowDnfSlider(true)}
            className="flex flex-col items-center justify-center py-2 px-1 rounded-xl bg-amber-900/10 hover:bg-amber-900/20 text-amber-950 active:scale-95 transition"
            title="Stopped Midway (DNF %)"
          >
            <PauseCircle className="w-4 h-4 mb-0.5 text-amber-900" />
            <span className="text-[10px] font-bold">Stopped %</span>
          </button>

          <button
            onClick={() => onWant(book.id)}
            className={`flex flex-col items-center justify-center py-2 px-1 rounded-xl border active:scale-95 transition ${
              isWanted
                ? 'bg-[#1A273B] text-[#F5E09B] border-[#D4AF37]'
                : 'bg-amber-50 hover:bg-amber-100 text-vellum-900 border-amber-900/25'
            }`}
          >
            <Bookmark className="w-4 h-4 mb-0.5" />
            <span className="text-[10px] font-bold">{isWanted ? 'Saved' : 'Want'}</span>
          </button>

          <button
            onClick={() => onRate(book.id, 'liked', 100)}
            className="flex flex-col items-center justify-center py-2 px-1 rounded-xl bg-[#1B3B2B] hover:bg-[#244E39] text-vellum-50 active:scale-95 transition"
          >
            <ThumbsUp className="w-4 h-4 mb-0.5 text-emerald-300" />
            <span className="text-[10px] font-bold">Liked</span>
          </button>

          <button
            onClick={() => onRate(book.id, 'loved', 100)}
            className="flex flex-col items-center justify-center py-2 px-1 rounded-xl bg-[#4A1D24] hover:bg-[#612630] text-[#F5E09B] border border-[#D4AF37]/50 active:scale-95 transition shadow-md"
          >
            <Heart className="w-4 h-4 mb-0.5 fill-[#D4AF37] text-[#D4AF37]" />
            <span className="text-[10px] font-bold">Loved It</span>
          </button>
        </div>
      )}
    </div>
  );

  // Z FOLD 7 UNFOLDED TWO-PAGE SPREAD LAYOUT
  if (isUnfolded) {
    return (
      <div className="w-full max-w-4xl mx-auto grid grid-cols-2 rounded-2xl overflow-hidden border-2 border-[#B59024]/60 shadow-[0_24px_60px_rgba(0,0,0,0.65)]">
        {/* Left Page: Hardcover + Ribbon + Page Thickness */}
        <div className="vellum-paper book-gutter-left p-5 flex flex-col items-center justify-center relative border-r border-amber-950/25">
          <div className="text-[10px] uppercase tracking-[0.22em] text-amber-900/60 font-semibold mb-3 flex items-center gap-1.5">
            <BookOpen className="w-3.5 h-3.5" /> Collector’s Plate • Tap Cover to Flip
          </div>
          {Cover3D}
          <div className="mt-4 flex items-center gap-3 text-[11px] text-amber-950/75 font-medium">
            <span>Spine Depth: {book.pages} pp.</span>
            <span>•</span>
            <span className="text-[#5C232C] font-semibold">Match Ribbon: {matchScore}%</span>
          </div>
        </div>

        {/* Right Page: Cream Vellum Typography & Stamps */}
        <div className="vellum-paper book-gutter-right p-5 flex flex-col justify-between">
          {DetailsPage}
        </div>
      </div>
    );
  }

  // COVER-SCREEN COMPACT SINGLE-CARD LAYOUT
  return (
    <div className="w-full max-w-md mx-auto vellum-paper rounded-2xl p-4 border border-[#B59024]/60 shadow-[0_20px_50px_rgba(0,0,0,0.6)]">
      <div className="mb-3.5">{Cover3D}</div>
      {DetailsPage}
    </div>
  );
}
