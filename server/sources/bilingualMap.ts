// Bilingual alias mapping for Myanmar Unicode <-> Romanized keywords on dhammadownload.com.
// Used strictly for matching user queries to real directory entries and audio links — never for generating data.

export interface KeywordAliasGroup {
  my: string[];
  en: string[];
  displayLabel: string;
  subtitle: string;
}

export const KEYWORD_ALIAS_GROUPS: KeywordAliasGroup[] = [
  {
    my: ['မိုးကုတ်', 'မိုးကုတ်ဆရာတော်', 'ဦးဝိမလ'],
    en: ['mogok', 'wimala', 'mogoksayadaw'],
    displayLabel: 'မိုးကုတ်ဆရာတော်',
    subtitle: 'Mogok Sayadaw · Vipassana & Paticcasamuppada',
  },
  {
    my: ['သီတဂူ', 'သီတဂူဆရာတော်', 'ဦးဉာဏိဿရ'],
    en: ['sitagu', 'sidagu', 'nyanissara', 'unyanissara'],
    displayLabel: 'သီတဂူဆရာတော်',
    subtitle: 'Sitagu Sayadaw U Nyanissara',
  },
  {
    my: ['နန္ဒမာလာ', 'နန္ဒမာလာဘိဝံသ', 'ပါမောက္ခချုပ်'],
    en: ['nandamala', 'nandamalabhivamsa'],
    displayLabel: 'ဒေါက်တာနန္ဒမာလာဘိဝံသ',
    subtitle: 'Dr. Nandamalabhivamsa · Abhidhamma & Sutta',
  },
  {
    my: ['ပိုင်းလော့', 'ပိုင်းလော့ဆရာတော်', 'ဇေယျပဏ္ဍိတ'],
    en: ['pilot', 'jeyapandita'],
    displayLabel: 'ပိုင်းလော့ဆရာတော်',
    subtitle: 'Pilot Sayadaw Ashin Jeyapandita',
  },
  {
    my: ['အောက်စဖို့ဒ်', 'ဓမ္မသာမိ'],
    en: ['oxford', 'dhammasami'],
    displayLabel: 'အောက်စဖို့ဒ်ဆရာတော်',
    subtitle: 'Oxford Sayadaw Dr. K. Dhammasami',
  },
  {
    my: ['ချမ်းမြေ့', 'ဇနကာဘိဝံသ'],
    en: ['chanmyay', 'janakabhivamsa'],
    displayLabel: 'ချမ်းမြေ့ဆရာတော်',
    subtitle: 'Chanmyay Sayadaw Ashin Janakabhivamsa',
  },
  {
    my: ['ဖားအောက်', 'ဖားအောက်ဆရာတော်'],
    en: ['paauk', 'pa-auk', 'pa auk'],
    displayLabel: 'ဖားအောက်ဆရာတော်',
    subtitle: 'Pa-Auk Tawya Sayadaw',
  },
  {
    my: ['မဟာစည်', 'မဟာစည်ဆရာတော်'],
    en: ['mahasi'],
    displayLabel: 'မဟာစည်ဆရာတော်',
    subtitle: 'Mahasi Sayadaw',
  },
  {
    my: ['ဇောတိက', 'ဦးဇောတိက'],
    en: ['jotika', 'ujotika'],
    displayLabel: 'ဆရာတော်ဦးဇောတိက',
    subtitle: 'Sayadaw U Jotika',
  },
  {
    my: ['သီလာနန္ဒ', 'ဦးသီလာနန္ဒ'],
    en: ['silananda'],
    displayLabel: 'ဆရာတော်ဦးသီလာနန္ဒ',
    subtitle: 'Sayadaw U Silananda',
  },
  {
    my: ['ဆန္ဒာဓိက', 'ရွှေပါရမီ'],
    en: ['sandadika'],
    displayLabel: 'အရှင်ဆန္ဒာဓိက',
    subtitle: 'Ashin Sandadika',
  },
  {
    my: ['မြောက်ဦး', 'ဝါယာမိန္ဒ'],
    en: ['mrauk', 'waryamainda'],
    displayLabel: 'မြောက်ဦးဆရာတော်',
    subtitle: 'Mrauk-U Sayadaw',
  },
  {
    my: ['အောင်ဆန်း', 'အောင်ဆန်းဆရာတော်'],
    en: ['aungsan'],
    displayLabel: 'အောင်ဆန်းဆရာတော်',
    subtitle: 'Aung San Sayadaw',
  },
  {
    my: ['သုမင်္ဂလ', 'ဒယ်အိုး'],
    en: ['thumingala'],
    displayLabel: 'ဆရာတော်ဦးသုမင်္ဂလ',
    subtitle: 'Sayadaw U Thumingala',
  },
  {
    my: ['မုံလယ်', 'ဦးသံဝရ'],
    en: ['monelei', 'thanwara'],
    displayLabel: 'မုံလယ်ဆရာတော်',
    subtitle: 'Mone Lei Sayadaw U Thanwara',
  },
  {
    my: ['ဓမ္မစကြာ'],
    en: ['dhammacakka', 'dhammasyatkyar', 'dhammasetkyar'],
    displayLabel: 'ဓမ္မစကြာ',
    subtitle: 'Dhammacakkappavattana Sutta',
  },
  {
    my: ['အနတ္တလက္ခဏာ', 'အနတ္တ'],
    en: ['anatta', 'anattalakkhana'],
    displayLabel: 'အနတ္တလက္ခဏာသုတ်',
    subtitle: 'Anattalakkhana Sutta',
  },
  {
    my: ['သတိပဋ္ဌာန်', 'မဟာသတိပဋ္ဌာန်', 'သတိ'],
    en: ['satipatthana', 'thatipahtan', 'mindfulness'],
    displayLabel: 'သတိပဋ္ဌာန်',
    subtitle: 'Satipatthana / Mindfulness',
  },
  {
    my: ['ပဋိစ္စသမုပ္ပါဒ်'],
    en: ['paticcasamuppada', 'dependent origination'],
    displayLabel: 'ပဋိစ္စသမုပ္ပါဒ်',
    subtitle: 'Paticcasamuppada',
  },
  {
    my: ['ဝိပဿနာ', 'အလုပ်ပေး'],
    en: ['vipassana', 'meditation', 'insight', 'alotepay', 'aloatpay'],
    displayLabel: 'ဝိပဿနာ',
    subtitle: 'Vipassana / Insight Meditation',
  },
  {
    my: ['အဘိဓမ္မာ'],
    en: ['abhidhamma'],
    displayLabel: 'အဘိဓမ္မာ',
    subtitle: 'Abhidhamma',
  },
  {
    my: ['မေတ္တာ'],
    en: ['metta', 'loving kindness', 'loving-kindness'],
    displayLabel: 'မေတ္တာ',
    subtitle: 'Metta / Loving-kindness',
  },
  {
    my: ['သီလ', 'သီလပေး'],
    en: ['sila', 'precepts', 'morality'],
    displayLabel: 'သီလ',
    subtitle: 'Sila / Moral Precepts',
  },
  {
    my: ['ဒါန'],
    en: ['dana', 'generosity'],
    displayLabel: 'ဒါန',
    subtitle: 'Dana / Generosity',
  },
  {
    my: ['ဝတ်ရွတ်စဉ်', 'ပရိတ်', 'ပဋ္ဌာန်း'],
    en: ['chanting', 'paritta', 'patthana'],
    displayLabel: 'ဝတ်ရွတ်စဉ်',
    subtitle: 'Chanting & Paritta',
  },
  {
    my: ['နိဗ္ဗာန်'],
    en: ['nibbana', 'nirvana'],
    displayLabel: 'နိဗ္ဗာန်',
    subtitle: 'Nibbana',
  },
  {
    my: ['မင်္ဂလသုတ်'],
    en: ['mangala', 'mangalasutta'],
    displayLabel: 'မင်္ဂလသုတ်',
    subtitle: 'Mangala Sutta',
  },
  {
    my: ['ကမ္မ', 'ကံ'],
    en: ['kamma', 'karma'],
    displayLabel: 'ကံနှင့်ကံ၏အကျိုး',
    subtitle: 'Kamma',
  },
];

export interface ExpandedQuery {
  raw: string;
  normalized: string;
  tokens: string[];
  expandedTokens: string[];
  hasMyanmar: boolean;
  hasLatin: boolean;
}

const MYANMAR_CHAR_RE = /[\u1000-\u109F\uAA60-\uAA7F]/;
const LATIN_CHAR_RE = /[A-Za-z]/;

export function expandSearchQuery(rawQuery: string): ExpandedQuery {
  const normalized = rawQuery.normalize('NFC').toLowerCase().trim();
  const baseTokens = normalized
    .split(/[\s,،။၊/\\|_+-]+/)
    .map((t) => t.trim())
    .filter((t) => t.length >= 2 || MYANMAR_CHAR_RE.test(t));

  const expandedSet = new Set<string>(baseTokens);
  if (normalized.length > 0) {
    expandedSet.add(normalized);
  }

  for (const group of KEYWORD_ALIAS_GROUPS) {
    const allTerms = [...group.my, ...group.en].map((t) => t.toLowerCase().normalize('NFC'));
    const hit = allTerms.some(
      (term) =>
        normalized.includes(term) ||
        baseTokens.some((tok) => tok.length >= 3 && (term.includes(tok) || tok.includes(term)))
    );
    if (hit) {
      for (const term of allTerms) {
        expandedSet.add(term);
      }
    }
  }

  return {
    raw: rawQuery,
    normalized,
    tokens: baseTokens.length > 0 ? baseTokens : normalized ? [normalized] : [],
    expandedTokens: Array.from(expandedSet),
    hasMyanmar: MYANMAR_CHAR_RE.test(rawQuery),
    hasLatin: LATIN_CHAR_RE.test(rawQuery),
  };
}
