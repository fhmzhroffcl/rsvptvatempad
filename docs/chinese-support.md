# Chinese support in TemPad OS 5.3.0

TemPad keeps the English and Bahasa Melayu interface fonts. Chinese is drawn only for glyphs those fonts do not contain.

## SD card setup

1. Download `tempad-cjk-fontpack-v5.3.0.zip`.
2. Unzip it.
3. Copy the `fonts` folder to the root of the SD card, so the card contains:
   - `/fonts/NotoSansSC/NotoSansSC_8.cpfont`
   - `/fonts/NotoSansSC/NotoSansSC_10.cpfont`
   - `/fonts/NotoSansSC/NotoSansSC_12.cpfont`
   - `/fonts/NotoSansSC/NotoSansSC_16.cpfont`
   - the matching `NotoSansTC` files for Traditional Chinese
4. Insert the card and restart the reader.

The firmware loads only the glyphs on the current screen, with a small cache. If the pack is missing and a book title or page contains Chinese, the library and reader show `CHINESE FONT PACK MISSING`.

TXT books may be UTF-8, GBK, or GB18030. The reader converts them before display.

## Credits

- Glyph fallback, `.cpfont` loading, and the SD font converter come from CrossPoint Reader.
- The font files are Noto Sans CJK SC and Noto Sans CJK TC from the Noto CJK project, used under the SIL Open Font License 1.1.
- Community CrossPoint CJK font catalogs, including `crosspoint-reader/crosspoint-fonts` and `CrossPoint-CJK/crosspoint-cjk-fonts`, use the same `.cpfont` layout.
