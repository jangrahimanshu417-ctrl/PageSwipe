// Multi-source discovery (Google Books + Open Library) + smart parsing
export async function searchRemoteBooks(query) {
  if (!query || !query.trim()) return [];
  const encoded = encodeURIComponent(query.trim());
  const results = [];

  try {
    const [gbRes, olRes] = await Promise.allSettled([
      fetch(`https://www.googleapis.com/books/v1/volumes?q=${encoded}&maxResults=6`),
      fetch(`https://openlibrary.org/search.json?q=${encoded}&limit=6`)
    ]);

    if (gbRes.status === 'fulfilled' && gbRes.value.ok) {
      const data = await gbRes.value.json();
      (data.items || []).forEach((item, idx) => {
        const info = item.volumeInfo || {};
        const snippet = item.searchInfo?.textSnippet
          ? item.searchInfo.textSnippet.replace(/<[^>]+>/g, '')
          : null;
        const pages = info.pageCount || 310;
        const cats = (info.categories || ['Fiction']).join(', ');
        const isFast = pages < 330 || /thriller|mystery|sci-fi|suspense/i.test(cats);
        results.push({
          id: `gb-${item.id || idx}`,
          title: info.title || 'Untitled Volume',
          author: (info.authors && info.authors[0]) || 'Unknown Author',
          pages,
          genre: (info.categories && info.categories[0]) || 'General Fiction',
          style: /nonfiction|business|philosophy|psychology|history/i.test(cats) ? 'Non-Fiction' : (/thriller|mystery|crime/i.test(cats) ? 'Thriller' : 'Warm Fiction'),
          pacing: pages < 260 ? 'Breakneck' : isFast ? 'Fast' : 'Steady',
          cognition: /philosophy|science|psychology|business/i.test(cats) ? 88 : 72,
          twists: /thriller|mystery|suspense/i.test(cats) ? 86 : 48,
          warmth: /romance|humor|juvenile|cozy/i.test(cats) ? 85 : 52,
          angst: /thriller|horror|war/i.test(cats) ? 74 : 32,
          coverColor: ['#4A1D24', '#1B3B2B', '#1A273B', '#341E38'][idx % 4],
          spineColor: '#1E1410',
          coverUrl: info.imageLinks?.thumbnail?.replace('http://', 'https://') || null,
          series: null,
          seriesNumber: null,
          synopsis: info.description
            ? info.description.slice(0, 340) + (info.description.length > 340 ? '...' : '')
            : 'Discovered via Google Books catalog. A curated volume matched against your Reading DNA profile.',
          firstSentence: snippet || `Chapter I opens in media res as ${info.title || 'the narrative'} sets its central stakes in motion.`,
          backBlurb: snippet || (info.subtitle || 'An edition sourced from Google Books with calibrated pacing metrics.'),
          greenFlag: pages <= 320 ? `Focused ${pages}-page runtime suited for brisk sessions` : `Richly developed ${pages}-page edition`,
          redFlag: pages > 420 ? 'Longer commitment; allow extra chapters for setup' : 'External metadata — verify opening hook on back cover',
          tags: pages < 320 ? ['weekend-binge'] : ['deep-focus'],
          monthRead: null
        });
      });
    }

    if (olRes.status === 'fulfilled' && olRes.value.ok) {
      const olData = await olRes.value.json();
      (olData.docs || []).slice(0, 5).forEach((doc, idx) => {
        const exists = results.some((r) => r.title.toLowerCase() === (doc.title || '').toLowerCase());
        if (exists) return;
        const pages = doc.number_of_pages_median || 295;
        const firstLine = Array.isArray(doc.first_sentence)
          ? doc.first_sentence[0]
          : typeof doc.first_sentence === 'string'
          ? doc.first_sentence
          : `Opening lines from ${doc.title}, cataloged in Open Library.`;
        results.push({
          id: `ol-${doc.key || idx}`,
          title: doc.title || 'Archival Edition',
          author: (doc.author_name && doc.author_name[0]) || 'Unknown Author',
          pages,
          genre: (doc.subject && doc.subject[0]) || 'Literary Fiction',
          style: 'Warm Fiction',
          pacing: pages < 300 ? 'Fast' : 'Steady',
          cognition: 76,
          twists: 60,
          warmth: 68,
          angst: 38,
          coverColor: ['#8A5A2B', '#1A273B', '#1B3B2B', '#4A1D24'][idx % 4],
          spineColor: '#241811',
          coverUrl: doc.cover_i ? `https://covers.openlibrary.org/b/id/${doc.cover_i}-L.jpg` : null,
          series: null,
          seriesNumber: null,
          synopsis: `First published in ${doc.first_publish_year || 'print'}. Sourced from Open Library archival records with community subject indexing.`,
          firstSentence: firstLine,
          backBlurb: `Archival edition by ${(doc.author_name && doc.author_name[0]) || 'the author'} (${pages} pages).`,
          greenFlag: doc.first_sentence ? 'Verified opening sentence available on flip side' : `Clean ${pages}-page edition`,
          redFlag: 'Archival synopsis — flip cover to sample prose voice',
          tags: pages < 320 ? ['weekend-binge'] : [],
          monthRead: null
        });
      });
    }
  } catch (err) {
    console.warn('Discovery fetch fallback:', err);
  }
  return results;
}

// Parse Goodreads CSV, Google Play Books Takeout CSV/HTML, or PageSwipe JSON
export function parseLibraryImport(rawText, fileName = '') {
  const trimmed = rawText.trim();
  // 1. Native PageSwipe JSON
  if (trimmed.startsWith('{') || trimmed.startsWith('[')) {
    const parsed = JSON.parse(trimmed);
    return { type: 'json', payload: parsed };
  }

  const importedBooks = [];
  const importedRatings = {};
  const importedWant = [];

  // 2. Google Play Books Takeout HTML
  if (trimmed.includes('<html') || trimmed.includes('<div') || fileName.endsWith('.html')) {
    const doc = new DOMParser().parseFromString(trimmed, 'text/html');
    const links = Array.from(doc.querySelectorAll('a, .title, h3, li'));
    const seen = new Set();
    links.forEach((el, idx) => {
      const txt = el.textContent?.trim();
      if (txt && txt.length > 3 && txt.length < 90 && !seen.has(txt.toLowerCase())) {
        seen.add(txt.toLowerCase());
        const id = `imp-gpb-${Date.now()}-${idx}`;
        importedBooks.push({
          id,
          title: txt,
          author: 'Google Play Library',
          pages: 310,
          genre: 'Imported Shelf',
          style: 'Thriller',
          pacing: 'Fast',
          cognition: 78,
          twists: 72,
          warmth: 60,
          angst: 42,
          coverColor: ['#4A1D24', '#1B3B2B', '#1A273B', '#8A5A2B'][idx % 4],
          spineColor: '#1E1410',
          coverUrl: null,
          series: null,
          seriesNumber: null,
          synopsis: `Imported from your Google Play Books library export (${fileName || 'Takeout'}).`,
          firstSentence: `Opening chapter of ${txt} from your personal Play Books shelf.`,
          backBlurb: 'Imported personal library edition.',
          greenFlag: 'Already in your personal Google Play Books collection',
          redFlag: 'Auto-calibrated metadata — rate to refine DNA',
          tags: ['imported'],
          monthRead: 'Imported'
        });
        importedWant.push(id);
      }
    });
    return { type: 'shelf', books: importedBooks.slice(0, 65), ratings: importedRatings, wantIds: importedWant.slice(0, 65) };
  }

  // 3. Goodreads / CSV Parser
  const lines = trimmed.split(/\r?\n/).filter(Boolean);
  if (lines.length > 1) {
    const headers = lines[0].split(',').map((h) => h.replace(/"/g, '').trim().toLowerCase());
    const titleIdx = headers.findIndex((h) => h.includes('title'));
    const authorIdx = headers.findIndex((h) => h.includes('author'));
    const pagesIdx = headers.findIndex((h) => h.includes('page'));
    const ratingIdx = headers.findIndex((h) => h.includes('my rating') || h === 'rating');
    const shelfIdx = headers.findIndex((h) => h.includes('exclusive shelf') || h.includes('shelf'));

    lines.slice(1).forEach((line, idx) => {
      const cols = line.match(/(".*?"|[^",]+)(?=\s*,|\s*$)/g) || line.split(',');
      const clean = (i) => (i >= 0 && cols[i] ? cols[i].replace(/^"|"$/g, '').trim() : '');
      const title = clean(titleIdx) || clean(0);
      if (!title) return;
      const author = clean(authorIdx) || 'Imported Author';
      const pages = parseInt(clean(pagesIdx), 10) || 320;
      const ratingNum = parseInt(clean(ratingIdx), 10) || 0;
      const shelf = clean(shelfIdx).toLowerCase();

      const id = `imp-csv-${Date.now()}-${idx}`;
      importedBooks.push({
        id,
        title,
        author,
        pages,
        genre: 'Library Import',
        style: pages < 330 ? 'Thriller' : 'Warm Fiction',
        pacing: pages < 300 ? 'Fast' : 'Steady',
        cognition: 80,
        twists: 74,
        warmth: 62,
        angst: 40,
        coverColor: ['#1A273B', '#4A1D24', '#1B3B2B', '#341E38'][idx % 4],
        spineColor: '#1B120E',
        coverUrl: null,
        series: null,
        seriesNumber: null,
        synopsis: `Imported from CSV library (${author}, ${pages} pages).`,
        firstSentence: `Opening passage of ${title} by ${author}.`,
        backBlurb: `Imported edition (${pages} pages).`,
        greenFlag: `Matched from your CSV shelf (${pages} pp.)`,
        redFlag: 'Imported entry — adjust shelf status anytime',
        tags: pages < 320 ? ['weekend-binge'] : [],
        monthRead: ratingNum > 0 ? 'Imported' : null
      });

      if (ratingNum >= 4) {
        importedRatings[id] = { status: ratingNum === 5 ? 'loved' : 'liked', percent: 100 };
      } else if (ratingNum === 1 || ratingNum === 2) {
        importedRatings[id] = { status: 'slow', percent: 25 };
      } else if (shelf.includes('to-read') || shelf.includes('want')) {
        importedWant.push(id);
      } else {
        importedWant.push(id);
      }
    });
  }

  return { type: 'shelf', books: importedBooks, ratings: importedRatings, wantIds: importedWant };
}
