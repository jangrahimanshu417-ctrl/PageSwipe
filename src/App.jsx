import React, { useState, useEffect, useMemo, useRef } from 'react';
import {
  Compass,
  Bookmark,
  Dna,
  Archive,
  LampDesk,
  Timer,
  Search,
  Sparkles,
  Upload,
  Download,
  Smartphone,
  BookOpenCheck,
  Heart,
  ThumbsUp,
  Snail,
  X
} from 'lucide-react';
import { INITIAL_BOOKS } from './data/books';
import { searchRemoteBooks, parseLibraryImport } from './utils/bookApi';
import { ambientEngine } from './utils/soundscape';
import BookCard from './components/BookCard';
import ReadingDnaView from './components/ReadingDnaView';
import WantShelfView from './components/WantShelfView';

const STORAGE_KEY = 'pageswipe_v2_4_collector_state';

const DEFAULT_DNA = {
  pacing: 86,
  twists: 88,
  cognition: 84,
  warmth: 64,
  concise: 78
};

export default function App() {
  // Load persisted state
  const loadInitialState = () => {
    try {
      const saved = localStorage.getItem(STORAGE_KEY);
      if (saved) return JSON.parse(saved);
    } catch (e) {}
    return {
      books: INITIAL_BOOKS,
      ratings: {
        'bk-1': { status: 'loved', percent: 100 },
        'bk-2': { status: 'liked', percent: 100 },
        'bk-5': { status: 'loved', percent: 100 },
        'bk-10': { status: 'loved', percent: 100 }
      },
      wantIds: ['bk-3', 'bk-6', 'bk-9'],
      pinnedIds: ['bk-3', 'bk-6'],
      dna: DEFAULT_DNA,
      initials: 'HJ'
    };
  };

  const initial = useMemo(() => loadInitialState(), []);
  const [books, setBooks] = useState(initial.books);
  const [ratings, setRatings] = useState(initial.ratings);
  const [wantIds, setWantIds] = useState(initial.wantIds);
  const [pinnedIds, setPinnedIds] = useState(initial.pinnedIds);
  const [dna, setDna] = useState(initial.dna);
  const [initials, setInitials] = useState(initial.initials || 'HJ');

  // Navigation & Filters
  const [activeTab, setActiveTab] = useState('discover');
  const [moodFilter, setMoodFilter] = useState('all');
  const [styleFilter, setStyleFilter] = useState('All');
  const [searchQuery, setSearchQuery] = useState('');
  const [isSearching, setIsSearching] = useState(false);

  // Z Fold 7 Unfolded Detection (>= 680px innerWidth or manual preview toggle)
  const [isUnfolded, setIsUnfolded] = useState(() => window.innerWidth >= 680);
  const [forceSpread, setForceSpread] = useState(null);

  // Ambient Soundscape & 25-Min Focus Timer
  const [soundMode, setSoundMode] = useState('off');
  const [showLampMenu, setShowLampMenu] = useState(false);
  const [timerSeconds, setTimerSeconds] = useState(0);
  const [timerActive, setTimerActive] = useState(false);

  // Finished-to-Rate Modal & Toast
  const [ratingModalBook, setRatingModalBook] = useState(null);
  const [toast, setToast] = useState(null);
  const fileInputRef = useRef(null);

  const showToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(null), 3200);
  };

  useEffect(() => {
    const onResize = () => {
      if (forceSpread === null) {
        setIsUnfolded(window.innerWidth >= 680);
      }
    };
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, [forceSpread]);

  const effectiveUnfolded = forceSpread !== null ? forceSpread : isUnfolded;

  // Persist to localStorage
  useEffect(() => {
    try {
      localStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({ books, ratings, wantIds, pinnedIds, dna, initials })
      );
    } catch (e) {}
  }, [books, ratings, wantIds, pinnedIds, dna, initials]);

  // 25-Minute Focus Timer Tick
  useEffect(() => {
    if (!timerActive) return;
    const id = setInterval(() => {
      setTimerSeconds((s) => {
        if (s <= 1) {
          setTimerActive(false);
          showToast('25-minute reading session complete!');
          return 0;
        }
        return s - 1;
      });
    }, 1000);
    return () => clearInterval(id);
  }, [timerActive]);

  const handleSoundSelect = (mode) => {
    setSoundMode(mode);
    ambientEngine.start(mode);
    setShowLampMenu(false);
    showToast(mode === 'off' ? 'Study lamp soundscape muted' : `Ambient ${mode} enabled`);
  };

  const toggleFocusTimer = () => {
    if (timerActive) {
      setTimerActive(false);
    } else {
      if (timerSeconds === 0) setTimerSeconds(25 * 60);
      setTimerActive(true);
      showToast('25-minute reading sprint started');
    }
  };

  // Match Score Calculation based on Reading DNA
  const computeMatchScore = (book) => {
    const isFast = book.pacing === 'Breakneck' || book.pacing === 'Fast' ? 92 : 55;
    const isConcise = book.pages <= 320 ? 92 : 62;
    const diff =
      Math.abs(dna.pacing - isFast) * 0.25 +
      Math.abs(dna.twists - (book.twists || 70)) * 0.3 +
      Math.abs(dna.cognition - (book.cognition || 75)) * 0.2 +
      Math.abs(dna.warmth - (book.warmth || 60)) * 0.15 +
      Math.abs(dna.concise - isConcise) * 0.1;
    return Math.max(64, Math.min(99, Math.round(100 - diff * 0.75)));
  };

  // Series & Author Continuity Logic
  const seriesStatusMap = useMemo(() => {
    const map = {};
    books.forEach((b) => {
      if (!b.series) return;
      const r = ratings[b.id];
      if (!r) return;
      if (r.status === 'loved' || r.status === 'liked') {
        map[b.series] = { action: 'promote', maxRatedNum: b.seriesNumber || 1 };
      } else if (r.status === 'slow' || r.status === 'dnf') {
        map[b.series] = { action: 'suppress' };
      }
    });
    return map;
  }, [books, ratings]);

  // Filtered & Ranked Discovery Deck
  const discoveryDeck = useMemo(() => {
    return books
      .filter((b) => {
        // Hide already rated books from deck
        if (ratings[b.id]) return false;

        // Suppress series if Book #1 was rated Too Slow or DNF
        if (b.series && seriesStatusMap[b.series]?.action === 'suppress') {
          return false;
        }

        // Style pill filter
        if (styleFilter !== 'All' && b.style !== styleFilter) return false;

        // Mood & Time Window Quick Filters
        if (moodFilter === 'weekend') {
          return b.pages < 320 && (b.pacing === 'Fast' || b.pacing === 'Breakneck');
        }
        if (moodFilter === 'mindbender') {
          return (b.cognition || 0) >= 80 && (b.twists || 0) >= 80;
        }
        if (moodFilter === 'cleanser') {
          return (b.warmth || 0) >= 80 && b.pages <= 320 && (b.angst || 50) <= 35;
        }
        if (moodFilter === 'nonfiction') {
          return b.style === 'Non-Fiction';
        }
        return true;
      })
      .sort((a, b) => {
        // Promote "Next in Series" if Book #1 was Loved/Liked
        const aSeries = a.series && seriesStatusMap[a.series]?.action === 'promote' ? 15 : 0;
        const bSeries = b.series && seriesStatusMap[b.series]?.action === 'promote' ? 15 : 0;
        return computeMatchScore(b) + bSeries - (computeMatchScore(a) + aSeries);
      });
  }, [books, ratings, seriesStatusMap, styleFilter, moodFilter, dna]);

  const currentBook = discoveryDeck[0] || null;

  const getSeriesBadge = (book) => {
    if (!book?.series) return null;
    const st = seriesStatusMap[book.series];
    if (st?.action === 'promote' && (book.seriesNumber || 1) > (st.maxRatedNum || 1)) {
      return `Next in Series • #${book.seriesNumber}`;
    }
    return `Series Book #${book.seriesNumber || 1}`;
  };

  // Rate book & dynamically recalibrate Reading DNA (including DNF % weighting)
  const handleRateBook = (bookId, status, percent = 100) => {
    const target = books.find((b) => b.id === bookId);
    const nowMonth = new Date().toLocaleDateString('en-US', { month: 'short', year: 'numeric' });

    setRatings((prev) => ({ ...prev, [bookId]: { status, percent } }));
    setWantIds((prev) => prev.filter((id) => id !== bookId));
    setPinnedIds((prev) => prev.filter((id) => id !== bookId));

    if (target) {
      setBooks((prev) =>
        prev.map((b) => (b.id === bookId ? { ...b, monthRead: b.monthRead || nowMonth } : b))
      );

      setDna((prev) => {
        const clamp = (v) => Math.max(20, Math.min(99, Math.round(v)));
        if (status === 'loved') {
          return {
            pacing: clamp(prev.pacing + (target.pacing === 'Breakneck' ? 3 : 1)),
            twists: clamp(prev.twists + (target.twists > 75 ? 3 : 1)),
            cognition: clamp(prev.cognition + (target.cognition > 80 ? 2 : 0)),
            warmth: clamp(prev.warmth + (target.warmth > 75 ? 3 : 0)),
            concise: clamp(prev.concise + (target.pages < 320 ? 2 : -1))
          };
        }
        if (status === 'liked') {
          return {
            ...prev,
            pacing: clamp(prev.pacing + 1),
            cognition: clamp(prev.cognition + 1)
          };
        }
        if (status === 'slow' || status === 'dnf') {
          // Early drop-offs (< 35%) penalize slow pacing more heavily than late drop-offs
          const earlyWeight = percent < 35 ? 5 : 2;
          return {
            ...prev,
            pacing: clamp(prev.pacing + earlyWeight),
            concise: clamp(prev.concise + (percent < 35 ? 3 : 1))
          };
        }
        return prev;
      });
    }

    const labelMap = {
      loved: 'Loved It! Reading DNA boosted',
      liked: 'Liked! Added to Spine Shelf',
      slow: 'Marked Too Slow — suppressing slow burns',
      dnf: `Logged Stopped Midway at ${percent}%`
    };
    showToast(labelMap[status] || 'Rating logged');
  };

  const handleToggleWant = (bookId) => {
    setWantIds((prev) => {
      if (prev.includes(bookId)) {
        showToast('Removed from Want-to-Read');
        return prev.filter((id) => id !== bookId);
      }
      showToast('Saved to Want-to-Read shelf');
      return [bookId, ...prev];
    });
  };

  const handleTogglePin = (bookId) => {
    setPinnedIds((prev) => {
      if (prev.includes(bookId)) return prev.filter((id) => id !== bookId);
      if (prev.length >= 3) {
        showToast('Top 3 Up Next queue is full — unpin one first');
        return prev;
      }
      showToast('Pinned to Top 3 Up Next queue');
      return [...prev, bookId];
    });
  };

  const handleRemoteSearch = async (e) => {
    e.preventDefault();
    if (!searchQuery.trim()) return;
    setIsSearching(true);
    const found = await searchRemoteBooks(searchQuery);
    setIsSearching(false);
    if (found.length === 0) {
      showToast('No additional external matches found');
      return;
    }
    setBooks((prev) => {
      const existingTitles = new Set(prev.map((b) => b.title.toLowerCase()));
      const fresh = found.filter((f) => !existingTitles.has(f.title.toLowerCase()));
      return [...fresh, ...prev];
    });
    setMoodFilter('all');
    setStyleFilter('All');
    showToast(`Added ${found.length} multi-source editions to your deck`);
  };

  // Export Native JSON Backup
  const handleExportJson = () => {
    const payload = JSON.stringify({ books, ratings, wantIds, pinnedIds, dna, initials }, null, 2);
    const blob = new Blob([payload], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `PageSwipe-Backup-${new Date().toISOString().slice(0, 10)}.json`;
    a.click();
    showToast('JSON library backup exported');
  };

  // Import JSON, Goodreads CSV, or Google Play Books HTML
  const handleFileImport = (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = (ev) => {
      try {
        const res = parseLibraryImport(ev.target.result, file.name);
        if (res.type === 'json') {
          const p = res.payload;
          if (p.books) setBooks(p.books);
          if (p.ratings) setRatings(p.ratings);
          if (p.wantIds) setWantIds(p.wantIds);
          if (p.pinnedIds) setPinnedIds(p.pinnedIds);
          if (p.dna) setDna(p.dna);
          if (p.initials) setInitials(p.initials);
          showToast('Full PageSwipe JSON backup restored');
        } else if (res.type === 'shelf') {
          setBooks((prev) => [...res.books, ...prev]);
          setRatings((prev) => ({ ...prev, ...res.ratings }));
          setWantIds((prev) => [...new Set([...res.wantIds, ...prev])]);
          showToast(`Imported ${res.books.length} books from ${file.name}`);
        }
      } catch (err) {
        showToast('Could not parse file — use JSON, CSV, or Play Books HTML');
      }
    };
    reader.readAsText(file);
    e.target.value = '';
  };

  const wantBooks = books.filter((b) => wantIds.includes(b.id));
  const ratedBookObjects = books
    .filter((b) => ratings[b.id])
    .map((b) => ({ ...b, rating: ratings[b.id] }));

  const formatTimer = (sec) => {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return `${m}:${s < 10 ? '0' : ''}${s}`;
  };

  return (
    <div className="min-h-screen bg-[#1C130F] text-vellum-100 flex flex-col">
      {/* Top Leather & Brass Collector Header */}
      <header className="sticky top-0 z-40 bg-[#261812]/95 backdrop-blur-md border-b border-[#D4AF37]/30 px-3 sm:px-6 py-2.5">
        <div className="max-w-5xl mx-auto flex items-center justify-between gap-2">
          <div className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-lg bg-[#4A1D24] cloth-texture border border-[#D4AF37] flex items-center justify-center shadow">
              <span className="font-serif font-extrabold text-sm gold-foil-text">PS</span>
            </div>
            <div>
              <div className="flex items-center gap-1.5">
                <h1 className="font-serif text-base sm:text-lg font-bold gold-foil-text leading-none">
                  PageSwipe
                </h1>
                <span className="text-[9px] px-1.5 py-0.5 rounded bg-[#4A1D24] text-[#F5E09B] border border-[#D4AF37]/40 font-bold">
                  v2.4
                </span>
              </div>
              <p className="text-[10px] text-vellum-200/65 mt-0.5">
                {effectiveUnfolded ? 'Z Fold 7 Spread Mode' : 'Cover Screen Deck'}
              </p>
            </div>
          </div>

          {/* Right Utility Controls: Spread Toggle, Focus Timer, Ambient Lamp */}
          <div className="flex items-center gap-1.5 sm:gap-2 relative">
            {/* Manual Spread Toggle for Testing/Orientation */}
            <button
              onClick={() => setForceSpread((prev) => (prev === null ? !isUnfolded : !prev))}
              className="px-2.5 py-1.5 rounded-lg bg-black/35 border border-[#D4AF37]/35 text-[11px] font-semibold text-[#F5E09B] flex items-center gap-1 hover:bg-black/55"
              title="Toggle Foldable Two-Page Spread / Single Card"
            >
              <Smartphone className="w-3.5 h-3.5 text-[#D4AF37]" />
              <span className="hidden sm:inline">
                {effectiveUnfolded ? '2-Page Spread' : 'Single Card'}
              </span>
            </button>

            {/* 25-Min Focus Reading Timer */}
            <button
              onClick={toggleFocusTimer}
              className={`px-2.5 py-1.5 rounded-lg border text-[11px] font-semibold flex items-center gap-1 transition ${
                timerActive
                  ? 'bg-[#1B3B2B] border-emerald-400/60 text-emerald-200'
                  : 'bg-black/35 border-[#D4AF37]/35 text-vellum-200'
              }`}
              title="25-Minute Reading Sprint Timer"
            >
              <Timer className="w-3.5 h-3.5 text-[#D4AF37]" />
              <span>{timerActive || timerSeconds > 0 ? formatTimer(timerSeconds) : '25m'}</span>
            </button>

            {/* Study Lamp Ambient Soundscapes */}
            <button
              onClick={() => setShowLampMenu((v) => !v)}
              className={`p-2 rounded-lg border transition ${
                soundMode !== 'off'
                  ? 'bg-[#8A5A2B]/40 border-[#D4AF37] text-[#F5E09B]'
                  : 'bg-black/35 border-[#D4AF37]/35 text-vellum-200'
              }`}
              title="Ambient Reading Soundscapes"
            >
              <LampDesk className="w-4 h-4" />
            </button>

            {showLampMenu && (
              <div className="absolute right-0 top-11 w-52 vellum-paper text-vellum-900 rounded-xl shadow-2xl border-2 border-[#B59024] p-2 z-50">
                <p className="text-[10px] font-bold uppercase tracking-widest text-[#5C232C] px-2 py-1">
                  Study Lamp Ambience
                </p>
                {[
                  { id: 'rain', label: 'Rain on Study Window' },
                  { id: 'fireplace', label: 'Crackling Hearth' },
                  { id: 'lofi', label: 'Vinyl Lo-Fi Warmth' },
                  { id: 'off', label: 'Silence (Off)' }
                ].map((opt) => (
                  <button
                    key={opt.id}
                    onClick={() => handleSoundSelect(opt.id)}
                    className={`w-full text-left px-2.5 py-1.5 rounded-lg text-xs font-semibold flex items-center justify-between ${
                      soundMode === opt.id
                        ? 'bg-[#4A1D24] text-[#F5E09B]'
                        : 'hover:bg-amber-950/10'
                    }`}
                  >
                    <span>{opt.label}</span>
                    {soundMode === opt.id && <span>•</span>}
                  </button>
                ))}
              </div>
            )}
          </div>
        </div>
      </header>

      {/* Main Content Area */}
      <main className="flex-1 px-3 sm:px-6 pt-3 pb-24 max-w-5xl w-full mx-auto">
        {activeTab === 'discover' && (
          <div className="space-y-3">
            {/* Multi-Source Search Bar */}
            <form onSubmit={handleRemoteSearch} className="max-w-2xl mx-auto flex gap-2">
              <div className="relative flex-1">
                <Search className="w-4 h-4 text-[#D4AF37] absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="Search Google Books + Open Library (author, title, vibe)..."
                  className="w-full pl-9 pr-3 py-2 rounded-xl bg-[#2A1B14] border border-[#D4AF37]/35 text-xs sm:text-sm text-vellum-100 placeholder:text-vellum-200/45 focus:outline-none focus:border-[#D4AF37]"
                />
              </div>
              <button
                type="submit"
                disabled={isSearching}
                className="px-3.5 py-2 rounded-xl bg-[#4A1D24] hover:bg-[#5E252E] text-[#F5E09B] text-xs font-bold border border-[#D4AF37]/50 shrink-0"
              >
                {isSearching ? 'Fetching...' : 'Discover'}
              </button>
            </form>

            {/* Mood & Time Window Quick Filter Pills */}
            <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-0.5 justify-start sm:justify-center">
              {[
                { id: 'all', label: 'All DNA Matches' },
                { id: 'weekend', label: '⚡ Weekend Binge (<320p)' },
                { id: 'mindbender', label: '🧠 Late-Night Mind-Bender' },
                { id: 'cleanser', label: '🍵 Palette Cleanser' },
                { id: 'nonfiction', label: '🏛️ Deep Focus Non-Fiction' }
              ].map((pill) => (
                <button
                  key={pill.id}
                  onClick={() => setMoodFilter(pill.id)}
                  className={`px-3 py-1 rounded-full text-[11px] font-semibold whitespace-nowrap border transition ${
                    moodFilter === pill.id
                      ? 'bg-[#D4AF37] text-[#1C130F] border-[#F5E09B] shadow'
                      : 'bg-[#2A1B14] text-vellum-200/85 border-[#D4AF37]/25 hover:border-[#D4AF37]/60'
                  }`}
                >
                  {pill.label}
                </button>
              ))}
            </div>

            {/* Active 3D Book Card / Two-Page Spread */}
            {currentBook ? (
              <div className="pt-1">
                <BookCard
                  book={currentBook}
                  matchScore={computeMatchScore(currentBook)}
                  isUnfolded={effectiveUnfolded}
                  seriesBadge={getSeriesBadge(currentBook)}
                  onRate={handleRateBook}
                  onWant={handleToggleWant}
                  isWanted={wantIds.includes(currentBook.id)}
                />
                <p className="text-center text-[11px] text-vellum-200/55 mt-2.5">
                  {discoveryDeck.length} calibrated volumes in queue • Tap hardcover to flip to Page 1 hook
                </p>
              </div>
            ) : (
              <div className="max-w-md mx-auto vellum-paper text-vellum-900 rounded-2xl p-6 text-center border border-[#B59024] mt-6">
                <Sparkles className="w-8 h-8 text-[#8C6D16] mx-auto mb-2" />
                <h3 className="font-serif text-lg font-bold">Shelf Filter Cleared</h3>
                <p className="text-xs text-amber-950/80 mt-1 mb-4">
                  You’ve reviewed every title matching this mood window. Reset filters or search Google Books + Open Library above.
                </p>
                <button
                  onClick={() => {
                    setMoodFilter('all');
                    setStyleFilter('All');
                  }}
                  className="px-4 py-2 rounded-xl bg-[#4A1D24] text-[#F5E09B] text-xs font-bold"
                >
                  Show All Books
                </button>
              </div>
            )}
          </div>
        )}

        {activeTab === 'want' && (
          <WantShelfView
            wantBooks={wantBooks}
            pinnedIds={pinnedIds}
            onTogglePin={handleTogglePin}
            onMarkFinished={(book) => setRatingModalBook(book)}
            onRemoveWant={handleToggleWant}
          />
        )}

        {activeTab === 'dna' && (
          <ReadingDnaView
            dna={dna}
            ratedBooks={ratedBookObjects}
            initials={initials}
            onExportPng={() => showToast('Ex-Libris PNG saved to Downloads')}
          />
        )}

        {activeTab === 'vault' && (
          <div className="max-w-2xl mx-auto space-y-4">
            <div className="vellum-paper text-vellum-900 rounded-2xl p-5 border border-[#B59024]/60 shadow-xl">
              <h3 className="font-serif text-xl font-bold mb-1">
                Library Importer & Collector Vault
              </h3>
              <p className="text-xs text-amber-950/75 mb-4">
                Bulk-import your 50–60 books from Google Play Books Takeout (HTML/CSV), Goodreads CSV, or restore a native PageSwipe JSON backup.
              </p>

              {/* Ex-Libris Monogram Customization */}
              <div className="mb-4 p-3 rounded-xl bg-amber-950/[0.05] border border-amber-900/20 flex items-center justify-between">
                <div>
                  <label className="block text-xs font-bold text-vellum-900">
                    Ex-Libris Bookplate Monogram
                  </label>
                  <span className="text-[11px] text-amber-950/70">
                    Etched onto your shareable PNG persona plate
                  </span>
                </div>
                <input
                  type="text"
                  maxLength={3}
                  value={initials}
                  onChange={(e) => setInitials(e.target.value.toUpperCase())}
                  className="w-16 text-center font-serif font-bold text-base py-1.5 rounded-lg bg-white border border-[#B59024] uppercase"
                />
              </div>

              <input
                ref={fileInputRef}
                type="file"
                accept=".json,.csv,.html,.txt"
                onChange={handleFileImport}
                className="hidden"
              />

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <button
                  onClick={() => fileInputRef.current?.click()}
                  className="py-3 px-4 rounded-xl bg-[#4A1D24] hover:bg-[#5E252E] text-[#F5E09B] text-xs font-bold flex items-center justify-center gap-2 border border-[#D4AF37]/60 shadow"
                >
                  <Upload className="w-4 h-4 text-[#D4AF37]" />
                  Import CSV / Play Books / JSON
                </button>

                <button
                  onClick={handleExportJson}
                  className="py-3 px-4 rounded-xl bg-[#1B3B2B] hover:bg-[#244E39] text-vellum-50 text-xs font-bold flex items-center justify-center gap-2 shadow"
                >
                  <Download className="w-4 h-4 text-emerald-300" />
                  Export Native JSON Backup
                </button>
              </div>
            </div>

            {/* Rated History Log */}
            <div className="vellum-paper text-vellum-900 rounded-2xl p-5 border border-[#B59024]/60 shadow-xl">
              <h4 className="font-serif text-base font-bold mb-3">
                Logged Signals & DNF History ({ratedBookObjects.length})
              </h4>
              <div className="space-y-2 max-h-72 overflow-y-auto pr-1">
                {ratedBookObjects.map((b) => (
                  <div
                    key={b.id}
                    className="flex items-center justify-between text-xs py-2 px-3 rounded-lg bg-amber-950/[0.04] border border-amber-900/15"
                  >
                    <div>
                      <span className="font-bold">{b.title}</span>
                      <span className="text-amber-950/70"> • {b.author}</span>
                    </div>
                    <span className="px-2 py-0.5 rounded-full font-bold uppercase text-[10px] bg-[#4A1D24] text-[#F5E09B]">
                      {b.rating.status === 'dnf'
                        ? `DNF @ ${b.rating.percent}%`
                        : b.rating.status}
                    </span>
                  </div>
                ))}
              </div>
            </div>
          </div>
        )}
      </main>

      {/* Mark Finished -> Rate Now Modal */}
      {ratingModalBook && (
        <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="vellum-paper text-vellum-900 max-w-sm w-full rounded-2xl p-5 border-2 border-[#D4AF37] shadow-2xl">
            <div className="flex items-center justify-between mb-2">
              <span className="text-[10px] font-bold uppercase tracking-widest text-[#5C232C]">
                Finished Reading
              </span>
              <button onClick={() => setRatingModalBook(null)}>
                <X className="w-4 h-4 text-stone-600" />
              </button>
            </div>
            <h3 className="font-serif text-lg font-bold leading-snug">
              {ratingModalBook.title}
            </h3>
            <p className="text-xs text-amber-950/75 mb-4">
              Rate now to immediately update your Reading DNA & Spine Shelf:
            </p>
            <div className="grid grid-cols-3 gap-2">
              <button
                onClick={() => {
                  handleRateBook(ratingModalBook.id, 'slow', 40);
                  setRatingModalBook(null);
                }}
                className="py-2.5 rounded-xl bg-stone-200 text-stone-800 text-xs font-bold flex flex-col items-center gap-1"
              >
                <Snail className="w-4 h-4" /> Too Slow
              </button>
              <button
                onClick={() => {
                  handleRateBook(ratingModalBook.id, 'liked', 100);
                  setRatingModalBook(null);
                }}
                className="py-2.5 rounded-xl bg-[#1B3B2B] text-vellum-50 text-xs font-bold flex flex-col items-center gap-1"
              >
                <ThumbsUp className="w-4 h-4 text-emerald-300" /> Liked
              </button>
              <button
                onClick={() => {
                  handleRateBook(ratingModalBook.id, 'loved', 100);
                  setRatingModalBook(null);
                }}
                className="py-2.5 rounded-xl bg-[#4A1D24] text-[#F5E09B] text-xs font-bold flex flex-col items-center gap-1 border border-[#D4AF37]"
              >
                <Heart className="w-4 h-4 fill-[#D4AF37]" /> Loved It
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Toast Feedback Banner */}
      {toast && (
        <div className="fixed bottom-20 left-1/2 -translate-x-1/2 z-50 bg-[#261812] text-[#F5E09B] px-4 py-2 rounded-full text-xs font-semibold border border-[#D4AF37] shadow-2xl whitespace-nowrap">
          {toast}
        </div>
      )}

      {/* Bottom Collector Navigation Bar */}
      <nav className="fixed bottom-0 inset-x-0 z-40 bg-[#261812]/95 backdrop-blur-md border-t border-[#D4AF37]/30 px-2 py-1.5">
        <div className="max-w-lg mx-auto grid grid-cols-4 gap-1">
          {[
            { id: 'discover', label: 'Discover', icon: Compass },
            { id: 'want', label: `Want (${wantIds.length})`, icon: Bookmark },
            { id: 'dna', label: 'Reading DNA', icon: Dna },
            { id: 'vault', label: 'Import/Vault', icon: Archive }
          ].map((tab) => {
            const Icon = tab.icon;
            const active = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                onClick={() => setActiveTab(tab.id)}
                className={`flex flex-col items-center justify-center py-1.5 rounded-xl transition ${
                  active
                    ? 'bg-[#4A1D24] text-[#F5E09B] border border-[#D4AF37]/50'
                    : 'text-vellum-200/65 hover:text-vellum-100'
                }`}
              >
                <Icon className={`w-4 h-4 mb-0.5 ${active ? 'text-[#D4AF37]' : ''}`} />
                <span className="text-[10px] font-bold">{tab.label}</span>
              </button>
            );
          })}
        </div>
      </nav>
    </div>
  );
}
