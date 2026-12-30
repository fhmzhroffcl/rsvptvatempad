# Chinese support in TemPad OS 5.3.0

TemPad keeps the English and Bahasa Melayu interface fonts. Chinese books use the SD font family `NotoSansCJK` for that book only. The saved reader font is left unchanged.

## SD card setup

1. Download `tempad-cjk-fontpack-v5.3.0.zip`.
2. Unzip it.
3. Copy the `fonts` folder to the root of the SD card, so the card contains `/fonts/NotoSansCJK/NotoSansCJK_8.cpfont` through `NotoSansCJK_18.cpfont`.
4. Insert the card and restart the reader.

The pack is one combined face. Simplified Chinese is the primary outline, and Traditional Chinese fills glyphs the Simplified face does not contain. Latin letters are included so a Chinese book can stay on this family.

A book is treated as Chinese when its language, title, or table of contents contains Chinese, or when one sample of the first chapter does. That decision is made once when the book opens. English books do not load the Chinese faces.

UI lists load a Chinese face only when a visible row contains Chinese. At most two UI faces stay resident, and unloading a face frees its `SdCardFont`.

TXT books may be UTF-8, GBK, or GB18030. Encoding is detected from a small sample, then the file is decoded in small chunks. UTF-8 files use the original streaming path. A UTF-8 BOM is removed only when the file starts with EF BB BF.

If the pack is missing and the open book is Chinese, the reader shows `CHINESE FONT PACK MISSING`.

## Credits

- Glyph fallback, `.cpfont` loading, and the SD font converter come from CrossPoint Reader. A Chinese book uses CrossPoint `sdFontSystem` as its reader font, which also attaches the UI fallbacks.
- The font files are Noto Sans CJK SC and Noto Sans CJK TC from the Noto CJK project, used under the SIL Open Font License 1.1.
- Community CrossPoint CJK font catalogs, including `crosspoint-reader/crosspoint-fonts` and `CrossPoint-CJK/crosspoint-cjk-fonts`, use the same `.cpfont` layout.
