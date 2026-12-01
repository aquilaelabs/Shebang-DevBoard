# Changelog

## 0.6.10: 2026-12-01

### Added

- A Clipboard history switch in Settings > Learning and privacy: off, no copies are kept and those kept are deleted (f19d4a7)

### Fixed

- A dotted name typed after a space, like .net, .env or .gitignore, keeps its full stop instead of becoming "use. net"; common dotfiles such as .gitignore and .bashrc are in the developer word list (3302b59)
- Resetting glide statistics in Settings can no longer freeze the screen when the keyboard is saving at the same moment (68d0e16)
- The paste chip previews a copied code block from its first visible text instead of showing only "…" when it starts with blank lines or indentation (68d0e16)
- The clipboard history no longer keeps copies made while the keyboard was last in a private browser tab or a password field, and copies older than a day are deleted on time even if you copy nothing new (f19d4a7)
- Tapping the mic again (or typing) while the keyboard is still connecting to Shebang Voice cancels dictation, instead of the microphone opening anyway (f19d4a7)
- Shebang Voice no longer stops or garbles the text when what you say comes out with accented letters or curly quotes (f19d4a7)
- Fixing a glided word in a private browser tab, email or address field no longer teaches glide where your strokes go (f19d4a7)

### Security

- The clipboard history only saves copied pictures that come from an app, not file addresses another app could use to make the keyboard copy its own files (f19d4a7)
- On Android 14 and later, only the keyboard can make Shebang Voice ask for the microphone (f19d4a7)

## 0.6.9: 2026-12-01

### Changed

- Settings → About's source link, the Voice download link and the privacy policy point to GitHub again, where the project is back from forge.nuffle.me (f6a15d3)
- The keyboard starts sooner and uses less memory: its word statistics load in one pass, and an index only the tests used is no longer built at every start (c1603ea)
- Typing never waits for learned words to be saved, and the keyboard does no work while it is hidden; the paste chip reads only the start of a long copy (c1603ea)
- Shebang Voice reads its speech model straight from the app instead of keeping a second 57 MB copy in its storage, and both apps' downloads are smaller (c1603ea)

### Fixed

- After tapping into a word to redo it and then tapping somewhere else, the next glide goes where you tapped instead of jumping back to replace that word; this happened in browsers and web apps that restart the keyboard as you tap (c1603ea)

## 0.6.8: 2026-11-24

### Changed

- The emoji panel has Enter in its bottom-right corner too, like the clipboard panel and the keys (dd2cb92)
- The emoji and clipboard panels' bottom-row keys look and press like the keyboard's keys (fd4e7c1)
- Typing waits less on apps that are slow to answer the keyboard: the text around the cursor is read only when a correction is in sight, not at every letter (a88b587)

### Fixed

- A word glided after a full stop now joins back into the address when you switch to the symbols for its @ (it stayed "Name. Surname@"), and switching to the symbols or emoji right after a sentence typed without its space ("soon.Love") splits it into two sentences again; web terminals no longer offer remembered addresses (1e9cbed)
- Typing a word offers the commonest words: after "t" the strip suggests "the" and "to" rather than "take" and "talk", after "co" "could" and "come" (79dbbd7)
- Ordinals stay as typed: "2nd", "3rd" and "4th" are no longer corrected to "2and", "3red" and "4the" (c4e2270)
- A word glided right after the strip suggested next words keeps its alternatives on the strip, so it can still be swapped (b8d2479)
- Backspace undoes the last autocorrect only where it happened: after you move the cursor elsewhere it no longer changes an earlier word (80ac3ad)
- In a web terminal, gliding with the cursor inside a word adds a word instead of replacing the one already sent (de26062)
- Deleting words by swiping from backspace or holding it works right after a word typed straight onto a full stop, and in a field you have just moved to (88efb48, 374de45)
- Tidy dictation keeps apologies: "I'm sorry, I can't make it." is no longer cut to "I can't make it." (ea763be)
- Tapping the dictation status line ("Listening — tap the mic to stop") no longer writes it into your text (7cb94b6)
- When the phone's storage is full the keyboard no longer crashes as it hides; what it learned is saved once there is room (b53829d)
- Deleting typed words no longer counts the glided word before them as a deleted glide in the diagnostics export (a03700e)
- Words with accents, such as café, cliché and Bogotá, can be glided (98c44f8)
- The setup and settings screens stop checking the keyboard's status once you leave them (1c850b0)
- A second finger during a cursor drag along the space bar no longer types a space (72d36ce)
- With shift on, letter keys show their capital accent as the hint (Á on A), and ß shifts to ẞ (390978b)
- The settings app no longer asks Google Play services for an emoji font (1477668)
- Shebang Voice carries the licence notices of the speech engine and model it ships (b72ddc3)
- Long-pressing the full stop shows all its symbols, in two rows, so @, #, $, %, &, * and / can be chosen; they ran off the screen (564fd85)
- Words dictated just before you moved to another field or app no longer arrive there after you have moved (97cdd8c)
- Shebang Voice no longer crashes when the keyboard hides while it is listening, and says so when its speech model cannot be loaded instead of crashing (97cdd8c)
- In apps that refresh their text box as you type, caps lock and a held Ctrl or Alt stay on, and a key you are already pressing is not lost (5b2e5a6)

### Security

- On Android 8 to 12, copies a password manager marks as sensitive are no longer kept in the clipboard history or shown on the paste chip; they were kept for 24 hours, or until removed if pinned, so remove any you pinned (6e4d82f)
- The keyboard uses Shebang Voice only when it is signed with the same key as the keyboard; any app installed under Voice's name could otherwise have typed into your fields (97cdd8c)

## 0.6.7: 2026-11-23

### Changed

- The clipboard panel has an Enter key in its bottom-right corner, as on the keyboard, so you can paste and send without going back to the keys (87af704)

### Fixed

- Typing or gliding "os" writes OS, as the computer pack has it, instead of Os (b362967)
- Typing an email address in an ordinary text field keeps it whole: no space after its full stop, even when you switch to the symbols for the @, and your remembered addresses are offered as you type it (995b669)

## 0.6.6: 2026-10-21

### Changed

- Settings → About's source link, the Voice download link and the privacy policy now point to the project's new home, forge.nuffle.me/aquilae-dev/Shebang-DevBoard. (46a3dc7)

### Fixed

- Fast typing keeps up: after each space the keyboard no longer does slow work that held up the next word, and each tap asks the app for its text fewer times, which matters most in apps that are busy while you type. (1a3f778, b1d63c5)

## 0.6.5: 2026-10-21

### Added

- After backspace removes a glided word, the strip offers the other words that stroke could have been; tap one to put it in its place (7c27b77)

### Fixed

- Tapping one word after another to redo it no longer misses the second tap, and the strip shows the tapped word sooner in busy apps. (8459c07)
- The paste chip comes back when a bracket or quote pair is put down in code mode, even after typing, so a copied text can go straight inside (28b8077)

## 0.6.4: 2026-10-16

### Changed

- Export diagnostics also says, for a deleted glided word, where its replacement stood among the words the stroke could have been (bands only, never the words) (64e990c)
- Switching between letters, symbols, emoji and the clipboard is instant again: the fade added in 0.6.3 is gone

### Fixed

- The microphone stays in the bar in symbols mode, and switching to symbols no longer stops dictation (de3bd5c)
- A form field in a browser (Firefox) opens on letters instead of symbols (df613c7)
- The emoji and clipboard panels show their content the first time they open, instead of an empty grid or the "nothing copied" message for a moment (5ef20d0)

## 0.6.3: 2026-10-14

### Changed

- The keyboard opens on letters every time it comes up, instead of the symbols you left it on; terminals still remember code mode (0204675)
- Switching between letters, symbols, emoji and the clipboard fades quickly instead of jumping (instant when Android's animations are off) (3ef6527)

### Fixed

- The keyboard no longer crashes when something is copied after you switch to another keyboard (d7f8471)
- Diagnostics no longer count a sentence deleted by holding backspace as glides read wrong, nor what you write after it as a replacement (d7f8471)

## 0.6.2: 2026-10-09

### Changed

- Export diagnostics also counts, for a glided word deleted on its own, whether the next word written was the same word, one the strip offered for it, or another word (counts only, never the words) (319ed44)

### Fixed

- A host name typed in a plain text box (test.neat.fish in a DNS form) is no longer split into sentences: a second full stop typed straight onto the part after a split puts the parts back together, and a glide after a dotted name's full stop continues it (298b3d8)

## 0.6.1: 2026-10-08

### Changed

- Exported diagnostics now say, for recent glides, how far each stroke went and how long it took (in coarse bands, never the stroke or the word), with one- and two-letter words counted apart, to tell a glide made on purpose from a tap that slid (7c3b169)

### Fixed

- The keyboard no longer crashes when you switch to another keyboard while it is open, and keeps what it learned in that last field (1b7a531)

## 0.6.0: 2026-10-06

### Added

- A Slang and abbreviations dictionary (lol, idk, tbh, brb and more), offered after every other word until you use them, and kept as you type them; turn it off in Settings > Dictionaries (3f355b5)

### Changed

- Words are ranked by how common they are, whichever dictionary they come from, and move up as you use them; your imported word lists start with the rarest everyday words, or by their frequency column if the file has one ('word,1234') (3f355b5)
- Release APKs are built reproducibly from their version tag: two clean builds of the same tag give the same bytes, and the release workflow publishes their checksums, so a downloaded APK can be checked against the source (df46b89)
- The settings screens' text now comes from string resources, so the app can be translated; counts read correctly in the singular (1 sample, 1 pack) (4d80f89)
- The keyboard's own text (what a screen reader says for keys, panels and bar items, the clipboard panel, word pack names and messages) also comes from string resources, ready for translation (0c79a33)
- Built for Android 17 (API 37), with the current Compose, core, lifecycle and activity libraries (c75d7dd)
- Saved email addresses are offered as cards only once you start typing one, so a password manager's card is not covered when the field opens; every saved address that matches shows (scrolling sideways at full size), and only once what you type can no longer be an ordinary word (1a2e11e)
- Chips above the keys that scroll now stop at the end of the row; a second swipe from there puts them away (1a2e11e)
- Commas, exclamation and question marks, colons and semicolons typed straight onto a word put a space in front of the next letter you type (a space you type yourself is the only one), and the letter after a sentence's end is capitalised even before its space appears (d8030a4)
- A full stop typed straight onto a word gets its space when the next word ends, unless the two joined are a name the word lists know (node.js, e.g., example.com, notes.txt) or one you kept joined: backspace right after the space goes in puts it back and remembers the name in your personal words (57a3ad3)

### Fixed

- Backspace in a web terminal (tmux or a shell in a browser) no longer sometimes goes missing on slower phones: it is sent as a key press (43cd22c)
- The setup screen and the settings pages no longer leave a blank band between their content and the keyboard (4d80f89)
- In code mode with bracket pairing on, a quote that closes one the paragraph already opened goes in alone, after a space or a full stop too, instead of starting a new pair (1069894)
- Dictionaries settings: the word counts keep their space before each pack's description again (2033157)
- Punctuation typed right after picking a word from the strip takes the place of the word's space even when the app is slow to report the cursor (067b283)

## 0.5.5: 2026-10-06

### Added

- Two words typed without the space between them are offered as two words on the strip ('ataco' offers 'a taco'), and common pairs are split on space ('thankyou' becomes 'thank you'); backspace right after puts back what you typed (cfea7b6)
- Export diagnostics can include the last 10 fields the keyboard opened in (which app, and what kind of field it said it was, never its text), to look into a problem in one app: turn on Include recent fields in Settings > About (1cfc532)

### Changed

- The enter key shows what it will do: the return arrow for a new line, a magnifier in search boxes, and an arrow where it goes, sends or finishes; screen readers say the action (a6610d2)

### Fixed

- Settings > About > Credits names every library the app ships, including the ones its libraries bring in, and says that five strokes from the FUTO swipe dataset are kept for tests (28f3de8)
- Enter runs the search in search boxes that allow several lines, such as the Play Store's, instead of adding a second line (d30f02a)
- The paste chip stays after you press space; it gives way when you start typing or gliding the next word, and does not come back for that copy (8dbc2cb)
- A glide that starts on the edge of backspace or the space bar no longer selects and deletes text: their swipes now only work while your finger stays in the bottom row, and the space-bar slide selects only when you turned shift on yourself (d53f8d9)
- Web terminals and other web pages that ask for no autocorrect (tmux or a shell in a browser) get exactly what you type: no autocorrect, no moved punctuation, and backspacing into a word no longer sends it again (7766f70)

## 0.5.4: 2026-10-05

### Fixed

- A tap clearly on a letter near the space bar no longer turns into a space just because the word could end there (typing 'toolchains' used to give 'tool chains'); the keyboard also stops making spaces from letter taps if you keep deleting them (78c89c1)
- Web addresses and email addresses are typed exactly: no autocorrect in address bars and email fields, and no spaces added for you in email fields (03a62b7)
- Punctuation after a word you ended with space, a picked suggestion or autocorrect goes against the word instead of after a space ('the .' is now 'the.'), and the space comes back before your next word (0949c13)
- Hundreds of computer and developer terms (USB, HDMI, BIOS, VPN, git, sudo, grep, touchpad, hotspot) can be typed and glided; typed in lowercase they keep their capitals ('cpu' becomes CPU) instead of being corrected to everyday words (193d0be)
- The settings gear on the terminal bar opens settings even when the app was left open in the background (334507f)
- Autocorrect fixes more typos: with where you tapped known, it looks two slips away in short words and three in long ones (on real typing data, typos fixed 76% to 81%, wrong corrections down) (924f8c9)
- In a browser's address bar, a glide after a word the browser completed from history adds the new word after what you glided (the completion goes) instead of replacing everything with it (3eedfc7)

### Changed

- A new logo: the Shebang mark, # and ! interlocked, as the app icon and on the #! key (3872dfe)
- Settings redesigned: a home page that shows how each page stands and whether DevBoard is your current keyboard, then clear pages for appearance, typing, corrections, sound, the terminal bar, voice, and learning and privacy (dc18e4b)
- The setup screen shows your progress through the three steps, and finished steps fold away (dc18e4b)
- Address bars space words again, since they double as search boxes: picked suggestions, glides and predictions get spaces; autocorrect stays off and the slash keeps the comma's place (0949c13)
- Better at technical writing: the word model now knows development and computer terms in context, so they glide and are predicted far more often (gliding them in technical sentences: 70% to 90% right), with everyday typing unchanged (283f0ac)

### Added

- Developer words like toolchain, monorepo, linter, websocket and Dockerfile are in the dictionary (78c89c1)
- Settings > Dictionaries > Built-in words: browse and search every word the keyboard ships with, delete ones you never want offered, and restore one or all from Removed (a38e598)
- Export diagnostics includes how your last 500 glides ended up (kept, fixed from the suggestions, glided again, edited or deleted), as counts by word length, to measure glide accuracy in real use (6764977)
- One-handed mode: the keys shrink to the left or right side, with buttons beside them to switch sides or go back to full width (Settings > Appearance, or a terminal bar item) (3103ff7)
- Undo, Redo, Select all, Cut, Copy and Paste on the terminal bar, done by the app itself so a terminal never gets a stray Ctrl+Z (3103ff7)
- A settings gear on the terminal bar (3103ff7)
- Settings > Learning and privacy > Personal words > Add a word: teach the keyboard a name or term by hand; it is offered and glided at once (371be02)
- Settings > Dictionaries: turn packs of brands and names, development words and computer terms on or off, and import your own word lists. Glide and suggestions prefer regular words, then names and your lists, then development words, then computer terms (6c59160)

## 0.5.0: 2026-10-03

### Changed

- Key preview and alternates draw inside the keyboard window; autocorrect and auto-capitalisation no longer do dictionary or editor work per keystroke on the main thread (9b385ff)
- Glide typing decodes while the finger moves and shows the word in the strip before you lift; it is far more accurate and uses the word before the cursor (33a992d)
- Glide reads real, imprecise swipes far better: tuned on a public set of a million real swipes, it picks the right word 89% of the time there, up from 81% (14a9011)
- Swipe adaptation learns slowly, ignores sloppy glides and only takes so much each day, so one careless day cannot throw it off (14a9011)
- A look of its own: keys drawn as raised keycaps, original backspace, return and shift glyphs, and a cursor mark on the space bar (60444dd)
- Suggestions while typing rank by how common words really are, so the likelier word comes first (2b0b9cf)
- With the number row on, the top-row letters no longer show or hold the digits (e9d5e53)
- Autocorrect leaves code alone: words like getUser, max_retries or user2, and any word already used in the text around the cursor (6ed70d9)
- Glide reads the two words before it, not one, from a larger language model (Tatoeba plus Common Voice's public-domain sentences): real swipes right first time 88.9% -> 91.0%, phrase glides 90.9% -> 91.2%. The app is 5.6 MB larger (7a090a2)
- Typed suggestions and autocorrect take the words before into account, as glide does: 'cut my haie' becomes 'hair', 'she can vook' becomes 'cook'. Words you typed right are still never changed (1a78b83)
- Holding backspace (or any repeating key) buzzes once when pressed instead of on every repeat; the key sound still repeats (afecda7)
- Autocorrect is on by default (it was off unless switched on in Settings); a word that begins a name in the code around, like 'max' of 'maxRetries', is left alone (3d46dff)
- Autocorrect fixes a few more typos and picks the wrong word less often (real taps: 78.4% of typos fixed instead of 77.7%); taps leave unusual words such as names alone a little more (0171d36)
- Autofill chips sit centred in the strip, and a sideways swipe puts them away so the terminal bar is back (bbf878b)
- The enter key always shows the enter icon; it no longer turns into an oversized 'Search', 'Go' or 'Send' label (it still does what the field asks) (fc07c2f)
- Reorder the terminal bar by dragging an item's handle in the bar editor, instead of up and down buttons (c7bba27)
- Dragging bar items in the editor is smooth (the other rows slide out of the way) and the list scrolls when you hold an item near the top or bottom (9c9b1ac)
- Swiping the chips away is a real swipe: they move with your finger and slide off, or spring back if you let go early (0a85acd)
- A tap that lands low on a letter just above the space bar types a space when the word looks finished, so thumbs that fall short of the bar still get their space (369c718)
- Autocorrect keeps the letters of a word you typed an apostrophe into (only the apostrophe may move), and leaves words joined by punctuation alone (f-droid, node.js) (5d8d5f1)
- Tapping space with the cursor inside a word splits it there; holding space moves past the word; the keyboard picker moved to holding #! (3d7052c)
- A word typed without its apostrophe gets one from the words before it: "I think its" becomes "I think it's", while "the dog wagged its" stays (1e952c8)
- Code mode's symbols are laid out like the usual phone symbol page (? and ! at the right of the third row), with backspace, comma, period and enter where they are in text mode; % and ^ are held on 5 and 6 (694ee3a)
- Glide forgives stopping short at turns, the way thumbs actually move: 91.0% of real swipes right instead of 90.6% (1484317)
- Glide reads strokes with a model trained on 900,000 real swipes: 93.7% of words right first time instead of 91.0% (a36a242)
- Suggestions after a space read the whole sentence with a model trained on the GPU: the next word is among the three 39% of the time instead of 36%, and glide gets the word right a little more often (4afa886)
- Autocorrect leaves a word alone when it looks meant as typed: cleanly tapped words the dictionary lacks, names capitalised mid-sentence and words in capitals; wrong corrections are halved (d777355)
- Switching to code mode or the number pad no longer changes the keyboard's height (3402fd4)
- Caps lock has its own shift glyph (two carets over a bar), so it no longer looks like one capital; backspace is drawn at the shift caret's thin weight (cb1fddd)
- Shebang Voice has its own icon (the mic) instead of Android's default (bd73d5d)
- Email fields have @ where the comma is (long-press it for the comma and _ - +), and fields whose hint asks for an email count as email fields too (5f7d634)

### Added

- Text mode: QWERTY with glide typing, suggestions, long-press alternates, auto-capitalisation, double-space period (925fd25)
- Code mode (#! key): every digit and printable ASCII symbol on one page plus arrow keys, no shift or long-press (925fd25)
- Terminal bar with sticky Ctrl/Alt/Shift/Meta, real KeyEvents for terminals, hold-to-repeat arrows and Del, snippets, and a JSON editor with import/export (925fd25)
- Field-aware behaviour: raw input for terminals, no suggestions or glide in password fields, numeric pad for number/phone/date, @ and / for email/URL (925fd25)
- Setup screen with the three enable/select/test steps and a Material 3 settings app (theme, height, haptics, sounds, glide, autocorrect, strip mode) (925fd25)
- Glided words go straight into the field and the keyboard never rewrites text on its own; a letter typed right after a glide starts a new word (9e09ad3)
- Phrase gliding: dip into the space bar mid-stroke to glide several words without lifting (Settings, off by default) (33a992d)
- Settings > Record glides keeps glides of prompted words on the phone to measure accuracy on real fingers (33a992d)
- Tap inside a word (or double-tap it) and glide to redo it, or pick one of its alternatives from the strip; tap between words to add one instead (9e09ad3)
- The keyboard learns your words and word pairs on the phone; new words become glidable after two uses; review or delete them in Settings > Personal words (Settings: Learn words I type) (3778f89)
- Glide adapts to where your swipes land on each key, learning most from the words you correct (Settings: Adapt glide to my swiping) (3778f89)
- Words in Android's personal dictionary can be glided and are suggested (3778f89)
- Settings > Personal words > Undo recent learning goes back to how learned words and swipe adaptation stood at the start of any of the last 14 days (14a9011)
- Twelve original themes (Night, Day, Phosphor, Amber, Deep Sea, Ember, Orchid, Forest, Paper, Glacier, Sand, High Contrast) plus Auto and Wallpaper, picked from swatches in Settings > Appearance; the setup and settings screens follow the theme (60444dd)
- Backspacing back to a word reopens it: the strip offers what else it could be, and a pick or a glide replaces it (5f70018)
- Code mode pairs brackets and quotes, steps over a closing one, and backspace between an empty pair takes both (Settings: Pair brackets and quotes) (6ed70d9)
- Swipe left from backspace to delete whole words, drag the space bar with shift on to select, and Undo and Redo keys on the default terminal bar (6ed70d9)
- The keyboard remembers text or code mode per app, and each app can have its own terminal bar (6ed70d9)
- Code-aware words: identifiers already in the text are suggested as you type and offered after a glide, and words glided in a row can be joined as camelCase or snake_case (8e1d2ae)
- Next-word suggestions: after a space the strip offers the three words most likely to come next; tap one to write it and get the next three. Settings > Next-word suggestions turns them off (7a090a2)
- Autofill in the strip (Android 11+): your password manager's suggestions show as chips above the keys, in the keyboard's colours; tap one to fill the form (d3bf76c)
- A glide can fix the glided word just before it when the two together clearly read otherwise (only that word, only while untouched, never one picked from the strip; tap it to change it back). Settings > Fix the last glided word (544fca1)
- Autocorrect weighs each typo by where your finger actually landed on the keys, and learns where your taps land: on real taps it fixes 77% of typos instead of 71%, and still never changes a word typed right. Settings > Adapt autocorrect to my taps; Undo recent learning covers it (d3eb58e)
- When space is about to autocorrect a word, the strip shows the correction in the accent colour and your word with a check mark: tap the check mark to keep what you typed (b4e6ef5)
- Keys follow where you tap: the keyboard learns your lean (say, a little left of each key) and types the key you meant, even with autocorrect off. On real taps, words typed right go from 81% to 88% (0da0ba7)
- Taps between keys go to the letter that makes a word: after 'th', a tap on the edge of w types e. Words come out right as tapped 97% of the time on real taps, up from 88%, before autocorrect does anything. Not in password, email, URL or code fields (9d68563)
- A chip offers to paste what you copied in the last few minutes (dots for passwords); tap to paste, swipe sideways to put it away (335456f)
- Voice typing through the new Shebang Voice add-on (a separate download): a mic at the end of the strip; speech is turned into text on the phone, sentence by sentence, and the keyboard itself never uses the microphone (d025d9f)
- Settings > About: version, licence, credits for everything the keyboard is built on, the source on GitHub, and Check for updates (opens the GitHub releases) (47c8012)
- Tidy dictation: um and uh, stutters and repeats are dropped, and spoken corrections work ('Tuesday, no wait, Wednesday'; 'scratch that'). On by default; Settings > Tidy dictation (0e07792)
- The dictionary knows names, places, brands and abbreviations (Paris, GitHub, YouTube, iPhone, URL, McDonald's), and a name typed in lowercase gets its capitals (6d500e2)
- Personal words has a search field: type part of a word to find it among the words the keyboard learned (2c526ea)
- Emoji and clipboard history panels, opened from the terminal bar (first two items by default; move or remove them in the bar editor); the clipboard history keeps pictures too, for apps that accept them (e6c7521)
- Hold shift for caps lock, as well as tapping it twice (cb1fddd)
- Backspacing back to a word autocorrect changed, even after typing on, offers what you typed, the correction and the other suggestion for what you typed (12a13dc)
- Email addresses you type into email fields are remembered and offered on the strip as you type them again; turn it off in Settings > Learning, forget them in Personal words (83479de)
- Export diagnostics (Settings > About): a file to send the developer with your settings and how your taps and glides lean, leaving out learned words, email addresses, the clipboard, your terminal bar and anything typed (ee022cf)
- Holding a lowercase letter offers its capital first in the row; sliding back down onto the key cancels the row and types the key itself (eb90a44)
- A privacy policy, in Settings > About and in the repository: nothing leaves the phone, what is kept and how to delete it (591f200)
- Holding backspace deletes whole words after a second (setting: Hold backspace for whole words) (1de6725)
- Works with TalkBack: every key is spoken as you explore, and lifting on a key (or a double tap) types it (df9c56a)
- Crash reports stay on the phone (where the code failed, no messages or dates) and are included in Export diagnostics, so a crash can be sent by choice (1aaea6a)

### Removed

- Check for updates is gone from Settings > About (the app will also be on Google Play, which allows updates only through Play); Source code still links to GitHub (a733a23)

### Fixed

- Glide can now produce apostrophe words (don't, it's), and it's, that's, let's and other 's contractions are in the word list (33a992d)
- Tapping inside a word and gliding no longer sometimes splits the word in two (4200999)
- Redoing a word no longer copies the capital of words like I or I'd onto the new word (14a9011)
- Autocorrect fixes far more typos (89% of one-slip typos in testing, from 58%): it weighs all suggestions by how common they are and how likely the slip is, corrects before punctuation, restores missing apostrophes (dont, cant, youre), and backspace right after undoes it (2b0b9cf)
- A lone i (and i'm, i'd, i'll, i've) is capitalised when the word ends (2b0b9cf)
- The setup screen has one settings button instead of two (e9d5e53)
- Tapping a word in the suggestion strip gives the same feedback (vibration, click) as a key (5f70018)
- Typing on at the end of a word (after backspacing into it, or when the app dropped the word being typed) takes in the whole word, so the underline and a suggestion cover all of it rather than only the new letters (61eb9d5)
- Fixing the last glided word no longer swaps a right word for a rare one ('to work pretty' could become 'to dirk pretty') (07c5515)
- The setup screen's title no longer slides under the status bar when the keyboard opens (75fd1a3)
- The keyboard height setting shows 110% (not 109%) and the other steps exactly (c5808bd)
- The terminal bar fades out before the mic instead of being cut off by it (3029383)
- A glide deleted by swiping left from backspace is no longer learned, so a wrong glide removed that way does not make the same mistake likelier next time (813a34f)
- A glided word you back up to and fix a few words later is no longer learned as the wrong word (012e58f)
- On a taller keyboard the letters no longer grow into the number and accent hints; the bar's fade by the mic is shorter (d2da3d2)
- A correction that arrives after you have started the next word is no longer lost: it goes in ahead of the word you are typing (2d0f189)
- Next-word suggestions no longer linger after the app changes the text (a message sent and the field cleared, a hardware keyboard) (018e3b3)
- Learned words, adaptation, email addresses and clipboard history can no longer be wiped by a damaged save file: it is set aside instead of overwritten, and saves cannot be cut off half-written; a damaged settings file falls back to the defaults instead of stopping the keyboard (101122c)
