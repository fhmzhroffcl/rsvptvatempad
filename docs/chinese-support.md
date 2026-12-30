# Chinese support in TemPad OS 5.3.0

TemPad keeps the English and Bahasa Melayu interface fonts. Chinese is drawn only for glyphs those fonts do not contain.

## SD card setup

1. Download `tempad-cjk-fontpack-v5.3.0.zip`.
2. Unzip it.
3. Copy the `fonts` folder to the root of the SD card, so the card contains:
   - `/fonts/NotoSansCJK/NotoSansCJK_8.cpfont`
   - `/fonts/NotoSansCJK/NotoSansCJK_10.cpfont`
   - `/fonts/NotoSansCJK/NotoSansCJK_12.cpfont`
   - `/fonts/NotoSansCJK/NotoSansCJK_14.cpfont`
   - `/fonts/NotoSansCJK/NotoSansCJK_16.cpfont`
   - `/fonts/NotoSansCJK/NotoSansCJK_18.cpfont`
4. Insert the card and restart the reader.

The pack is one combined face. Simplified Chinese is the primary outline, and Traditional Chinese fills glyphs the Simplified face does not contain. The firmware checks that the pack is present at boot and loads a size only when that size is drawn. At most four sizes stay resident.

TXT books may be UTF-8, GBK, or GB18030. Encoding is detected from a small sample, then the file is decoded in small chunks. UTF-8 files use the original streaming path.

If the pack is missing and a book title, chapter title, or opening text contains Chinese, the library and the normal reader show `CHINESE FONT PACK MISSING`.

## Credits

- Glyph fallback, `.cpfont` loading, and the SD font converter come from CrossPoint Reader. Per-glyph fallback uses CrossPoint `GfxRenderer::setGlyphFallbackFont`.
- The font files are Noto Sans CJK SC and Noto Sans CJK TC from the Noto CJK project, used under the SIL Open Font License 1.1.
- Community CrossPoint CJK font catalogs, including `crosspoint-reader/crosspoint-fonts` and `CrossPoint-CJK/crosspoint-cjk-fonts`, use the same `.cpfont` layout. CPR-vCodex forks such as `muttiangelo/cpr-vcodex` keep Chinese on the SD card rather than in flash.
