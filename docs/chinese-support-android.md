# Chinese support on the Android S4 app

TemPad RSVP 5.3.0 draws Simplified and Traditional Chinese in book text and contents, and leaves the English and Bahasa Melayu terminal UI on the same monospace faces.

## Rendering

Latin letters stay in the selected RSVP or UI face. Chinese glyphs use a per-run fallback: a system Noto CJK or Droid Sans Fallback face when the device has one, otherwise the bundled Noto Sans SC subset under the SIL Open Font License. The fallback is used for RSVP chunks, contents, shelf titles and authors, bookmarks, the reader title, and generated covers.

## Reading

Chinese is split into short word or character groups. `。！？` end a sentence and `，、；：` pause. Mixed Chinese and English keeps English words whole. A chunk that contains Chinese is centered, and Bionic is turned off for that chunk.

TXT files are read as UTF-8, including a BOM, then GB18030, GBK, or Big5 when the bytes are Chinese. Headings such as `第一章` and `第二回` become contents rows. English books keep the old whitespace tokens, so their bookmarks and progress stay put. Older Chinese bookmarks are mapped from the previous whitespace positions onto the new groups.

## Covers and shelf

Cover lookup keeps Chinese characters in the title and author match, and does not force an English-only search for a Chinese title. The shelf is a horizontal row of large covers, with the title and author under each cover.
