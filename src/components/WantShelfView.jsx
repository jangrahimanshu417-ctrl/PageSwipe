import React from 'react';
import { Pin, CheckCircle, Trash2, Clock, Sparkles, BookOpen } from 'lucide-react';

export default function WantShelfView({
  wantBooks,
  pinnedIds,
  onTogglePin,
  onMarkFinished,
  onRemoveWant
}) {
  const pinnedBooks = wantBooks.filter((b) => pinnedIds.includes(b.id));
  const regularBooks = wantBooks.filter((b) => !pinnedIds.includes(b.id));

  const renderCard = (book, isPinned) => {
    const estHours = ((book.pages || 300) / 50).toFixed(1);
    return (
      <div
        key={book.id}
        className={`vellum-paper rounded-xl p-3.5 border transition shadow-md flex flex-col sm:flex-row sm:items-center justify-between gap-3 ${
          isPinned ? 'border-2 border-[#D4AF37] bg-[#FDF8EC]' : 'border-amber-900/25'
        }`}
      >
        <div className="flex items-start gap-3">
          {/* Mini Cloth Spine Badge */}
          <div
            className="w-10 h-14 rounded-r-md rounded-l-xs cloth-texture border border-[#D4AF37]/50 shrink-0 flex items-center justify-center shadow"
            style={{ backgroundColor: book.coverColor || '#4A1D24' }}
          >
            <BookOpen className="w-4 h-4 text-[#F5E09B]" />
          </div>

          <div>
            <div className="flex flex-wrap items-center gap-1.5">
              {isPinned && (
                <span className="px-2 py-0.5 rounded-full bg-[#4A1D24] text-[#F5E09B] text-[9px] font-bold uppercase tracking-wider">
                  Up Next #{pinnedIds.indexOf(book.id) + 1}
                </span>
              )}
              <span className="text-[10px] font-semibold text-amber-900/75 inline-flex items-center gap-1">
                <Clock className="w-3 h-3" /> ~{estHours} hrs at 50 pp/hr ({book.pages} pp.)
              </span>
            </div>
            <h4 className="font-serif text-base font-bold text-vellum-900 leading-snug mt-0.5">
              {book.title}
            </h4>
            <p className="text-xs text-amber-950/75">{book.author} • {book.genre}</p>
          </div>
        </div>

        <div className="flex items-center gap-1.5 self-end sm:self-center">
          <button
            onClick={() => onTogglePin(book.id)}
            className={`px-2.5 py-1.5 rounded-lg text-xs font-semibold flex items-center gap-1 border transition ${
              isPinned
                ? 'bg-[#D4AF37]/25 border-[#B59024] text-vellum-900'
                : 'bg-amber-950/5 border-amber-900/20 text-vellum-800 hover:bg-amber-950/10'
            }`}
            title="Pin to Top 3 Up Next Queue"
          >
            <Pin className="w-3.5 h-3.5" /> {isPinned ? 'Pinned' : 'Pin Top 3'}
          </button>

          <button
            onClick={() => onMarkFinished(book)}
            className="px-2.5 py-1.5 rounded-lg bg-[#1B3B2B] hover:bg-[#244E39] text-vellum-50 text-xs font-semibold flex items-center gap-1 shadow-sm"
          >
            <CheckCircle className="w-3.5 h-3.5 text-emerald-300" /> Finished → Rate
          </button>

          <button
            onClick={() => onRemoveWant(book.id)}
            className="p-1.5 rounded-lg text-stone-500 hover:text-red-700 hover:bg-red-950/10"
            title="Remove from Want Shelf"
          >
            <Trash2 className="w-4 h-4" />
          </button>
        </div>
      </div>
    );
  };

  return (
    <div className="max-w-4xl mx-auto space-y-5 pb-8">
      {/* Top 3 Up Next Queue */}
      <div className="bg-[#2B1812] cloth-texture rounded-2xl p-4 sm:p-5 border border-[#D4AF37]/50 shadow-xl">
        <div className="flex items-center justify-between mb-3">
          <div>
            <h3 className="font-serif text-lg font-bold gold-foil-text flex items-center gap-2">
              <Sparkles className="w-4 h-4 text-[#D4AF37]" /> “Up Next” Top 3 Queue
            </h3>
            <p className="text-xs text-vellum-200/75">
              Pin up to 3 priority reads with estimated reading runtime
            </p>
          </div>
          <span className="px-2.5 py-1 rounded-full bg-black/40 border border-[#D4AF37]/40 text-[#F5E09B] text-xs font-bold">
            {pinnedBooks.length} / 3 Pinned
          </span>
        </div>

        {pinnedBooks.length === 0 ? (
          <div className="rounded-xl border border-dashed border-[#D4AF37]/35 p-4 text-center text-xs text-vellum-200/70">
            No reads pinned yet. Tap “Pin Top 3” on any saved volume below to queue it up.
          </div>
        ) : (
          <div className="space-y-2.5">{pinnedBooks.map((b) => renderCard(b, true))}</div>
        )}
      </div>

      {/* Full Want-to-Read Shelf */}
      <div className="vellum-paper rounded-2xl p-4 sm:p-5 border border-[#B59024]/60 shadow-xl">
        <h3 className="font-serif text-lg font-bold text-vellum-900 mb-3">
          Saved Want-to-Read Shelf ({wantBooks.length})
        </h3>
        {wantBooks.length === 0 ? (
          <p className="text-xs text-amber-900/70 italic py-6 text-center">
            Your Want-to-Read shelf is empty. Tap “Want” on any book in Discover or import your CSV/Play Books list.
          </p>
        ) : (
          <div className="space-y-2.5">
            {regularBooks.map((b) => renderCard(b, false))}
            {regularBooks.length === 0 && pinnedBooks.length > 0 && (
              <p className="text-xs text-amber-900/70 italic text-center py-2">
                All saved books are currently pinned in your Top 3 queue above.
              </p>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
