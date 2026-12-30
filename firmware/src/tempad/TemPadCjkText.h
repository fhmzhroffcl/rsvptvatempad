#pragma once

#include <cstdint>
#include <string>

#include "GbkTable.h"

namespace tempad {
namespace cjk {

inline int utf8Len(unsigned char c) {
  if (c < 0x80) return 1;
  if ((c & 0xE0) == 0xC0) return 2;
  if ((c & 0xF0) == 0xE0) return 3;
  if ((c & 0xF8) == 0xF0) return 4;
  return 1;
}

inline uint32_t nextCodepoint(const char*& p) {
  const unsigned char c = static_cast<unsigned char>(*p);
  if (!c) return 0;
  const int n = utf8Len(c);
  uint32_t cp = c;
  if (n == 2) cp = c & 0x1F;
  else if (n == 3) cp = c & 0x0F;
  else if (n == 4) cp = c & 0x07;
  for (int i = 1; i < n && p[i]; ++i) cp = (cp << 6) | (static_cast<unsigned char>(p[i]) & 0x3F);
  p += n;
  return cp;
}

inline uint32_t nextCodepointPeek(const std::string& text) {
  const char* p = text.c_str();
  return nextCodepoint(p);
}

inline bool isCjkCodepoint(uint32_t cp) {
  return (cp >= 0x3400 && cp <= 0x9FFF) || (cp >= 0xF900 && cp <= 0xFAFF) || (cp >= 0x3000 && cp <= 0x303F) ||
         (cp >= 0xFF00 && cp <= 0xFFEF) || (cp >= 0x20000 && cp <= 0x2FA1F);
}

inline bool containsCjk(const char* text) {
  if (!text) return false;
  const char* p = text;
  while (*p) {
    if (isCjkCodepoint(nextCodepoint(p))) return true;
  }
  return false;
}

inline bool isBreakableCjk(uint32_t cp) {
  return (cp >= 0x3400 && cp <= 0x9FFF) || (cp >= 0xF900 && cp <= 0xFAFF) || (cp >= 0x20000 && cp <= 0x2FA1F);
}

// Closing punctuation must not start a line; opening punctuation must not end one.
inline bool noLineStart(uint32_t cp) {
  switch (cp) {
    case ',':
    case '.':
    case '!':
    case '?':
    case ':':
    case ';':
    case ')':
    case ']':
    case '}':
    case 0x3001:
    case 0x3002:
    case 0xFF0C:
    case 0xFF0E:
    case 0xFF01:
    case 0xFF1F:
    case 0xFF1A:
    case 0xFF1B:
    case 0xFF09:
    case 0x3011:
    case 0x300D:
    case 0x300F:
    case 0x201D:
    case 0x2019:
    case 0x2026:
      return true;
    default:
      return false;
  }
}

inline bool noLineEnd(uint32_t cp) {
  switch (cp) {
    case '(':
    case '[':
    case '{':
    case 0xFF08:
    case 0x3010:
    case 0x300C:
    case 0x300E:
    case 0x201C:
    case 0x2018:
      return true;
    default:
      return false;
  }
}

inline bool isCjkPunctuation(uint32_t cp) {
  return noLineStart(cp) || noLineEnd(cp) || cp == 0x3001 || cp == 0x3002;
}

inline void appendUtf8(std::string& out, uint32_t cp) {
  if (cp < 0x80) {
    out.push_back(static_cast<char>(cp));
  } else if (cp < 0x800) {
    out.push_back(static_cast<char>(0xC0 | (cp >> 6)));
    out.push_back(static_cast<char>(0x80 | (cp & 0x3F)));
  } else if (cp < 0x10000) {
    out.push_back(static_cast<char>(0xE0 | (cp >> 12)));
    out.push_back(static_cast<char>(0x80 | ((cp >> 6) & 0x3F)));
    out.push_back(static_cast<char>(0x80 | (cp & 0x3F)));
  } else {
    out.push_back(static_cast<char>(0xF0 | (cp >> 18)));
    out.push_back(static_cast<char>(0x80 | ((cp >> 12) & 0x3F)));
    out.push_back(static_cast<char>(0x80 | ((cp >> 6) & 0x3F)));
    out.push_back(static_cast<char>(0x80 | (cp & 0x3F)));
  }
}

inline bool validUtf8(const std::string& text) {
  const unsigned char* p = reinterpret_cast<const unsigned char*>(text.data());
  const unsigned char* end = p + text.size();
  while (p < end) {
    if (*p < 0x80) {
      p++;
      continue;
    }
    int n = utf8Len(*p);
    if (n == 1 || p + n > end) return false;
    uint32_t cp = n == 2 ? (*p & 0x1F) : n == 3 ? (*p & 0x0F) : (*p & 0x07);
    for (int i = 1; i < n; ++i) {
      if ((p[i] & 0xC0) != 0x80) return false;
      cp = (cp << 6) | (p[i] & 0x3F);
    }
    const uint32_t min = n == 2 ? 0x80 : n == 3 ? 0x800 : 0x10000;
    if (cp < min || cp > 0x10FFFF || (cp >= 0xD800 && cp <= 0xDFFF)) return false;
    p += n;
  }
  return true;
}

inline uint32_t gb18030Four(unsigned char b1, unsigned char b2, unsigned char b3, unsigned char b4) {
  if (b1 < 0x81 || b1 > 0xFE || b2 < 0x30 || b2 > 0x39 || b3 < 0x81 || b3 > 0xFE || b4 < 0x30 || b4 > 0x39) return 0;
  const uint32_t index = ((b1 - 0x81u) * 10u + (b2 - 0x30u)) * 1260u + (b3 - 0x81u) * 10u + (b4 - 0x30u);
static const uint32_t kGb18030Ranges[][3] = {
  {0,35,128},
  {36,37,165},
  {38,44,169},
  {45,49,178},
  {50,80,184},
  {81,88,216},
  {89,94,226},
  {95,95,235},
  {96,99,238},
  {100,102,244},
  {103,103,248},
  {104,104,251},
  {105,108,253},
  {109,125,258},
  {126,132,276},
  {133,147,284},
  {148,171,300},
  {172,174,325},
  {175,178,329},
  {179,207,334},
  {208,305,364},
  {306,306,463},
  {307,307,465},
  {308,308,467},
  {309,309,469},
  {310,310,471},
  {311,311,473},
  {312,312,475},
  {313,340,477},
  {341,427,506},
  {428,442,594},
  {443,543,610},
  {544,544,712},
  {545,557,716},
  {558,740,730},
  {741,741,930},
  {742,748,938},
  {749,749,962},
  {750,804,970},
  {805,818,1026},
  {819,819,1104},
  {820,7921,1106},
  {7922,7923,8209},
  {7924,7924,8215},
  {7925,7926,8218},
  {7927,7933,8222},
  {7934,7942,8231},
  {7943,7943,8241},
  {7944,7944,8244},
  {7945,7949,8246},
  {7950,8061,8252},
  {8062,8147,8365},
  {8148,8148,8452},
  {8149,8151,8454},
  {8152,8163,8458},
  {8164,8173,8471},
  {8174,8235,8482},
  {8236,8239,8556},
  {8240,8261,8570},
  {8262,8263,8596},
  {8264,8373,8602},
  {8374,8379,8713},
  {8380,8380,8720},
  {8381,8383,8722},
  {8384,8387,8726},
  {8388,8389,8731},
  {8390,8391,8737},
  {8392,8392,8740},
  {8393,8393,8742},
  {8394,8395,8748},
  {8396,8400,8751},
  {8401,8405,8760},
  {8406,8415,8766},
  {8416,8418,8777},
  {8419,8423,8781},
  {8424,8436,8787},
  {8437,8438,8802},
  {8439,8444,8808},
  {8445,8481,8816},
  {8482,8484,8854},
  {8485,8495,8858},
  {8496,8520,8870},
  {8521,8602,8896},
  {8603,8935,8979},
  {8936,8945,9322},
  {8946,9045,9372},
  {9046,9049,9548},
  {9050,9062,9588},
  {9063,9065,9616},
  {9066,9075,9622},
  {9076,9091,9634},
  {9092,9099,9652},
  {9100,9107,9662},
  {9108,9110,9672},
  {9111,9112,9676},
  {9113,9130,9680},
  {9131,9161,9702},
  {9162,9163,9735},
  {9164,9217,9738},
  {9218,9218,9793},
  {9219,11328,9795},
  {11329,11330,11906},
  {11331,11333,11909},
  {11334,11335,11913},
  {11336,11345,11917},
  {11346,11360,11928},
  {11361,11362,11944},
  {11363,11365,11947},
  {11366,11369,11951},
  {11370,11371,11956},
  {11372,11374,11960},
  {11375,11388,11964},
  {11389,11681,11979},
  {11682,11685,12284},
  {11686,11686,12292},
  {11687,11691,12312},
  {11692,11693,12319},
  {11694,11713,12330},
  {11714,11715,12351},
  {11716,11722,12436},
  {11723,11724,12447},
  {11725,11729,12535},
  {11730,11735,12543},
  {11736,11981,12586},
  {11982,11988,12842},
  {11989,12101,12850},
  {12102,12335,12964},
  {12336,12347,13200},
  {12348,12349,13215},
  {12350,12383,13218},
  {12384,12392,13253},
  {12393,12394,13263},
  {12395,12396,13267},
  {12397,12509,13270},
  {12510,12552,13384},
  {12553,12850,13428},
  {12851,12961,13727},
  {12962,12972,13839},
  {12973,13737,13851},
  {13738,13822,14617},
  {13823,13918,14703},
  {13919,13932,14801},
  {13933,14079,14816},
  {14080,14297,14964},
  {14298,14584,15183},
  {14585,14697,15471},
  {14698,15582,15585},
  {15583,15846,16471},
  {15847,16317,16736},
  {16318,16433,17208},
  {16434,16437,17325},
  {16438,16480,17330},
  {16481,16728,17374},
  {16729,17101,17623},
  {17102,17121,17997},
  {17122,17314,18018},
  {17315,17319,18212},
  {17320,17401,18218},
  {17402,17417,18301},
  {17418,17858,18318},
  {17859,17908,18760},
  {17909,17910,18811},
  {17911,17914,18814},
  {17915,17915,18820},
  {17916,17935,18823},
  {17936,17938,18844},
  {17939,17960,18848},
  {17961,18663,18872},
  {18664,18702,19576},
  {18703,18813,19620},
  {18814,18961,19738},
  {18962,19042,19887},
  {19043,33468,40870},
  {33469,33469,59244},
  {33470,33470,59336},
  {33471,33483,59367},
  {33484,33484,59413},
  {33485,33489,59417},
  {33490,33496,59423},
  {33497,33500,59431},
  {33501,33504,59437},
  {33505,33512,59443},
  {33513,33519,59452},
  {33520,33535,59460},
  {33536,33549,59478},
  {33550,37844,59493},
  {37845,37920,63789},
  {37921,37947,63866},
  {37948,38028,63894},
  {38029,38037,63976},
  {38038,38063,63986},
  {38064,38064,64016},
  {38065,38065,64018},
  {38066,38068,64021},
  {38069,38074,64025},
  {38075,38075,64034},
  {38076,38077,64037},
  {38078,39107,64042},
  {39108,39108,65074},
  {39109,39112,65093},
  {39113,39113,65107},
  {39114,39114,65112},
  {39115,39115,65127},
  {39116,39264,65132},
  {39265,39393,65375},
  {39394,39419,65510},
  {189000,1237575,65536},
};
  int lo = 0;
  int hi = static_cast<int>(sizeof(kGb18030Ranges) / sizeof(kGb18030Ranges[0])) - 1;
  while (lo <= hi) {
    const int mid = (lo + hi) / 2;
    if (index < kGb18030Ranges[mid][0]) hi = mid - 1;
    else if (index > kGb18030Ranges[mid][1]) lo = mid + 1;
    else return kGb18030Ranges[mid][2] + (index - kGb18030Ranges[mid][0]);
  }
  return 0;
}

inline uint32_t decodeGbkPair(unsigned char lead, unsigned char trail) {
  if (lead < 0x81 || lead > 0xFE || trail < 0x40 || trail > 0xFE || trail == 0x7F) return 0;
  return kGbkTable[lead - 0x81][trail - 0x40];
}

enum class TextEncoding { Utf8, Gb18030, Windows1252 };

inline bool validUtf8Prefix(const uint8_t* data, size_t n, bool allowTruncatedTail) {
  size_t i = 0;
  if (n >= 3 && data[0] == 0xEF && data[1] == 0xBB && data[2] == 0xBF) i = 3;
  while (i < n) {
    if (data[i] < 0x80) {
      i++;
      continue;
    }
    const int len = utf8Len(data[i]);
    if (len == 1) return false;
    if (i + static_cast<size_t>(len) > n) return allowTruncatedTail;
    uint32_t cp = len == 2 ? (data[i] & 0x1F) : len == 3 ? (data[i] & 0x0F) : (data[i] & 0x07);
    for (int k = 1; k < len; ++k) {
      if ((data[i + k] & 0xC0) != 0x80) return false;
      cp = (cp << 6) | (data[i + k] & 0x3F);
    }
    const uint32_t min = len == 2 ? 0x80 : len == 3 ? 0x800 : 0x10000;
    if (cp < min || cp > 0x10FFFF || (cp >= 0xD800 && cp <= 0xDFFF)) return false;
    i += static_cast<size_t>(len);
  }
  return true;
}

inline TextEncoding sniffEncoding(const uint8_t* data, size_t n) {
  if (validUtf8Prefix(data, n, true)) return TextEncoding::Utf8;
  int cjkPairs = 0;
  int bad = 0;
  int win1252 = 0;
  for (size_t i = 0; i < n;) {
    const uint8_t b = data[i];
    if (b < 0x80) {
      i++;
      continue;
    }
    if (b >= 0x80 && b <= 0x9F) win1252++;
    if (i + 3 < n) {
      const uint32_t cp4 = gb18030Four(b, data[i + 1], data[i + 2], data[i + 3]);
      if (cp4) {
        if (isCjkCodepoint(cp4)) cjkPairs++;
        i += 4;
        continue;
      }
    }
    if (i + 1 < n) {
      const uint32_t cp = decodeGbkPair(b, data[i + 1]);
      if (cp) {
        if (isCjkCodepoint(cp)) cjkPairs++;
        i += 2;
        continue;
      }
    }
    bad++;
    i++;
  }
  // Windows-1252 English uses 0x80-0x9F. GBK never uses 0x80 as a lead or trail.
  if (cjkPairs >= 2 && cjkPairs > bad && win1252 == 0) return TextEncoding::Gb18030;
  return TextEncoding::Windows1252;
}

inline uint32_t windows1252(uint8_t b) {
  static const uint16_t kMap[32] = {0x20AC, 0x81, 0x201A, 0x0192, 0x201E, 0x2026, 0x2020, 0x2021,
                                    0x02C6, 0x2030, 0x0160, 0x2039, 0x0152, 0x8D, 0x017D, 0x8F,
                                    0x90, 0x2018, 0x2019, 0x201C, 0x201D, 0x2022, 0x2013, 0x2014,
                                    0x02DC, 0x2122, 0x0161, 0x203A, 0x0153, 0x9D, 0x017E, 0x0178};
  if (b < 0x80) return b;
  if (b < 0xA0) return kMap[b - 0x80];
  return b;
}

// Decode one chunk. `carry` holds an incomplete trailing sequence from the previous chunk.
inline void decodeChunk(TextEncoding enc, const uint8_t* data, size_t n, std::string& carry, std::string& out, bool last) {
  std::string buf = carry;
  buf.append(reinterpret_cast<const char*>(data), n);
  carry.clear();
  if (enc == TextEncoding::Utf8) {
    size_t keep = buf.size();
    if (!last && keep > 0) {
      size_t i = keep;
      while (i > 0 && (static_cast<unsigned char>(buf[i - 1]) & 0xC0) == 0x80) i--;
      if (i > 0) {
        const int need = utf8Len(static_cast<unsigned char>(buf[i - 1]));
        if (need > 1 && keep - (i - 1) < static_cast<size_t>(need)) keep = i - 1;
      }
    }
    out.append(buf, 0, keep);
    carry.assign(buf, keep, std::string::npos);
    return;
  }
  size_t i = 0;
  while (i < buf.size()) {
    const uint8_t b = static_cast<uint8_t>(buf[i]);
    if (enc == TextEncoding::Windows1252) {
      appendUtf8(out, windows1252(b));
      i++;
      continue;
    }
    if (b < 0x80) {
      out.push_back(static_cast<char>(b));
      i++;
      continue;
    }
    if (!last && i + 1 >= buf.size()) break;
    if (i + 3 < buf.size() || (last && i + 3 < buf.size())) {
      const uint32_t cp4 = (i + 3 < buf.size())
                               ? gb18030Four(b, static_cast<uint8_t>(buf[i + 1]), static_cast<uint8_t>(buf[i + 2]),
                                             static_cast<uint8_t>(buf[i + 3]))
                               : 0;
      if (cp4) {
        appendUtf8(out, cp4);
        i += 4;
        continue;
      }
    } else if (!last && b >= 0x81) {
      break;
    }
    if (i + 1 < buf.size()) {
      const uint32_t cp = decodeGbkPair(b, static_cast<uint8_t>(buf[i + 1]));
      if (cp) {
        appendUtf8(out, cp);
        i += 2;
        continue;
      }
    } else if (!last) {
      break;
    }
    appendUtf8(out, 0xFFFD);
    i++;
  }
  if (i < buf.size()) carry.assign(buf, i, std::string::npos);
}

inline size_t trimIncompleteTail(const std::string& text, TextEncoding enc) {
  if (text.empty()) return 0;
  if (enc == TextEncoding::Utf8) {
    size_t i = text.size();
    size_t cont = 0;
    while (i > 0 && (static_cast<unsigned char>(text[i - 1]) & 0xC0) == 0x80) {
      i--;
      cont++;
    }
    if (i == 0) return 0;
    const unsigned char lead = static_cast<unsigned char>(text[i - 1]);
    const int need = utf8Len(lead);
    if (need > 1 && cont + 1 < static_cast<size_t>(need)) return i - 1;
    return text.size();
  }
  if (enc == TextEncoding::Gb18030) {
    const unsigned char last = static_cast<unsigned char>(text.back());
    if (last >= 0x81) return text.size() - 1;
  }
  return text.size();
}

// Decode UTF-8, GBK, or GB18030 into UTF-8. Valid UTF-8 is returned unchanged.
inline std::string decodeToUtf8(const std::string& input) {
  if (input.size() >= 3 && static_cast<unsigned char>(input[0]) == 0xEF &&
      static_cast<unsigned char>(input[1]) == 0xBB && static_cast<unsigned char>(input[2]) == 0xBF) {
    return input.substr(3);
  }
  if (validUtf8(input)) return input;
  std::string out;
  out.reserve(input.size() * 2);
  for (size_t i = 0; i < input.size();) {
    const unsigned char b = static_cast<unsigned char>(input[i]);
    if (b < 0x80) {
      out.push_back(static_cast<char>(b));
      i++;
      continue;
    }
    if (i + 3 < input.size()) {
      const uint32_t cp = gb18030Four(b, static_cast<unsigned char>(input[i + 1]),
                                      static_cast<unsigned char>(input[i + 2]), static_cast<unsigned char>(input[i + 3]));
      if (cp) {
        appendUtf8(out, cp);
        i += 4;
        continue;
      }
    }
    if (i + 1 < input.size()) {
      const uint32_t cp = decodeGbkPair(b, static_cast<unsigned char>(input[i + 1]));
      if (cp) {
        appendUtf8(out, cp);
        i += 2;
        continue;
      }
    }
    appendUtf8(out, 0xFFFD);
    i++;
  }
  return out;
}

inline bool prefersTraditional(const char* text) {
  if (!text) return false;
  const char* p = text;
  while (*p) {
    const uint32_t cp = nextCodepoint(p);
    switch (cp) {
      case 0x570B:  // 國
      case 0x5B78:  // 學
      case 0x9AD4:  // 體
      case 0x81FA:  // 臺
      case 0x7063:  // 灣
      case 0x8207:  // 與
      case 0x70BA:  // 為
      case 0x9019:  // 這
      case 0x4F86:  // 來
      case 0x6642:  // 時
      case 0x6703:  // 會
      case 0x8AAA:  // 說
      case 0x5C0D:  // 對
      case 0x958B:  // 開
      case 0x95DC:  // 關
      case 0x9580:  // 門
      case 0x554F:  // 問
      case 0x984C:  // 題
      case 0x767C:  // 發
      case 0x73FE:  // 現
      case 0x7D93:  // 經
      case 0x66F8:  // 書
      case 0x6771:  // 東
      case 0x8ECA:  // 車
      case 0x9CE5:  // 鳥
      case 0x9B5A:  // 魚
      case 0x9F8D:  // 龍
      case 0x9EDE:  // 點
      case 0x7121:  // 無
      case 0x842C:  // 萬
      case 0x5C08:  // 專
      case 0x696D:  // 業
      case 0x500B:  // 個
      case 0x5011:  // 們
      case 0x5F9E:  // 從
      case 0x898B:  // 見
      case 0x8A9E:  // 語
      case 0x8A71:  // 話
      case 0x8A8D:  // 認
      case 0x8B58:  // 識
      case 0x8B80:  // 讀
      case 0x5BEB:  // 寫
      case 0x807D:  // 聽
      case 0x8CB7:  // 買
      case 0x8CE3:  // 賣
      case 0x9577:  // 長
      case 0x9589:  // 閉
      case 0x96FB:  // 電
      case 0x98A8:  // 風
      case 0x98DB:  // 飛
      case 0x99AC:  // 馬
      case 0x9AD8:  // skip; 高 is shared
        if (cp != 0x9AD8) return true;
        break;
      default:
        break;
    }
  }
  return false;
}

}  // namespace cjk
}  // namespace tempad
