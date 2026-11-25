# Decisions

Every choice that was not obvious, with the reason and, for accuracy changes, the measurements on held-out
data. Newest first at the top, then the original design notes.

- **No Check for updates** (0.5.4, the owner's decision, with Google Play in view: Play allows updates only
  through Play): a newer release is installed from the
  [releases page](https://forge.nuffle.me/aquilae-dev/Shebang-DevBoard/releases) or, once it is there, from
  Play. The app downloads and installs nothing itself: that would need network access and the install-packages
  permission, which together are what Android's malware scanning looks for in a keyboard. A newer APK
  installed over the old one updates it in place, keeping settings and learned words, as long as both were
  signed with the same key. Settings > About links to the source on forge.nuffle.me instead.

- **Settings as a home page of categories** (0.5.2, the owner's ask for a polished layout): one long list of
  about forty rows became a home page and eight pages. The home page shows the app, whether it is the
  current keyboard (with Set up when not), and one row per page with a glyph and a summary of how that page
  stands, so most people read what they need without opening anything. Rows sit on cards of the theme's key
  colour with the design's small radii and spacing; small choices are segmented buttons. The category
  glyphs are drawn for this project, in the key glyphs' idiom, since the Material core icon set has no
  keyboard, speaker or prompt. Setup lost its app bar for the mark and name, gained a progress line, and
  a finished step shrinks to its header.

- **One-handed mode** (0.5.2): the keys take 77% of the width, docked left or right, and the space beside
  them holds two large buttons: a chevron that moves the keys to the other side and a two-headed arrow
  for full width. 77% puts the far edge within a thumb's reach on a 6.7-inch phone while each key stays
  about as wide as a full keyboard's in landscape split view; the height is unchanged, so the app does not
  move. The keys are laid out afresh for the narrower width (geometry, glide model, tap model), so glide
  and autocorrect work as at full width; learned tap offsets are in key widths and carry over. The emoji
  and clipboard panels still take the full width. It is a setting (Settings > Appearance > One-handed mode)
  and a bar item, and the side is remembered while the mode is off.

- **Editing from the bar goes through the app** (0.5.2): Undo, Redo, All, Cut, Copy and Paste ask the app
  to do them (`InputConnection.performContextMenuAction`) instead of sending Ctrl+Z and friends. The old
  default bar's Undo and Redo were Ctrl+Z keys, which a text field takes as undo but a terminal takes as
  "suspend the job", and web pages and Compose fields often ignore. An app that does not take an action
  (most terminals) gets nothing, except Paste, which then types the clipboard's text. They replace the
  default bar's Undo and Redo; a bar already customised keeps what it has, and the editor's Action chip
  adds any of them.

- **A settings gear on the bar** (0.5.2): settings were reachable only from the launcher. The gear is the
  default bar's third item, after emoji and clipboard, drawn as a single-colour glyph like them; it opens
  settings in their own task and hides the keyboard.

- **Adding a word by hand** (0.5.2): Settings > Learning and privacy > Personal words > Add a word. The word is known
  at once (counted as used twice, the learning threshold), written as typed, and checked by the same rule
  as learned words (2 to 32 letters, `'`, `-` and `_` inside), since the glide trie and the suggester work on
  those. A word removed from the built-in dictionary is restored when added. Like learned words it can be
  forgotten if it goes unused while thousands of others are learned (the 5,000-word cap); typing it keeps it.

- **The Shebang mark** (the owner chose concept B of three): # and ! interlocked, the #'s bars cut parallel
  to the slanted ! with a 2.5-unit gap, so they break around it. The app icon draws the # in the accent
  green and the ! in white on the Night background; the #! key draws it in the key's text colour, so it
  follows every theme (TalkBack still says "Code mode"). The gaps are real shapes, not a background-coloured
  knockout, so the same drawing is the icon's monochrome layer for Android's themed icons.
  `tools/shebang_mark.py` holds the geometry and writes both the icon's paths and `KeyIcons.SHEBANG`.

- **Glide accuracy from real use** (the owner's question: can the keyboard measure it from the fixes?):
  each glided word gets one outcome once it is final (the 8-word hold, or the field changing):
  kept, fixed from the strip (a swap right after, or a pick after tapping into it), glided again, edited
  (typed or backspaced into), deleted (backspace right after the glide, or a swipe-delete), or fixed by the
  next glide. `GlideOutcomes` keeps the outcome and the word's length for the last 500, never the word, and
  Export diagnostics reports them overall and by length; not where an app asks keyboards not to learn.
  What it cannot see counts as kept: a fix after leaving the field or past the hold, and a wrong word never
  noticed, so the real error rate is a little higher than it shows; a deletion may be a change of mind.

- **The built-in dictionary can be edited** (the owner's design): Settings > Dictionaries > Built-in words
  lists the bundled words (search by prefix) with a delete button each; Removed lists the deleted ones with
  Restore and Restore all. Removed words (`RemovedWords`, exact spellings in `removed_words.json`) are left
  out when the language is built, so they are not suggested, glided or corrected to, and a learned word
  does not bring one back; Android's personal dictionary still can, being the user's own list. The keyboard
  rebuilds the next time it opens after an edit.

- **Letters turning into spaces, made less eager** (the owner's report, 4 Oct: typing "toolchains", a tap
  plainly on c became a space after "tool"). Three changes to the space-from-letters rule (see "Thumbs that
  miss the space bar get a space" below):
  1. A letter the word's odds call unlikely counts as at least 15% likely against the space
     (`TapModel.LETTER_FLOOR`). The odds' own floor spreads 10% over 26 letters, so a word the dictionary
     lacks ("tool" then "chains") made the letter cost more than any tap position could outweigh: such a c
     turned into a space 0.01 of a key below its middle, now 0.19 to 0.34 below it (the key's edge is at
     0.5). On TSI's 9,854 bottom-row and bar taps, with each person's offsets: letters made spaces 17 -> 5,
     spaces typed 99.9% -> 99.8%, wrong 23 -> 14. Floors from 2% to 30% all lowered the total; 15% was
     the lowest, chosen on the same data (one setting, a flat curve).
  2. For someone who taps low (the owner's taps land 0.14 of a key below the middles, c 0.19), a tap
     above where they aim at the letter stays the letter, and their lean moves where their space taps are
     expected; only a lean down counts, so the check never loosens (TSI's people lean at most 0.03 down,
     and nothing changes for them; with everyone moved 0.14 lower, letters made spaces 50 -> 43).
  3. It learns whether it helps (`SpaceHabit`, the owner's earlier wish to detect rather than add a
     toggle): each space made from a letter tap is kept, or taken back by the very next key being
     backspace. When more than a fifth of the recent ones (fading by 0.97 each, at least three) are taken
     back, the help turns off for that user; Reset glide and tap adaptation turns it on again. Most people
     would keep about 97% (TSI). The tallies are in Export diagnostics.
- **A word the browser completes is not redone by the next glide** (the owner's report, 5 Oct: in Firefox's
  address bar, glide a word, history fills in a URL, and the next glide replaced the whole thing). Firefox
  (and Chrome) complete what was typed by writing the rest of a URL after the cursor without moving it:
  glide "exam", read "exam|ple.com/". The keyboard's rule "a cursor strictly inside a word was put there by
  the user, so a glide redoes that word" then took "example" as the target, and the next glide replaced it;
  the browser dropped the rest. Now letters right after a cursor that still stands on the last glide's text
  count as the app's completion (`appCompletedAfterGlide`: the keyboard itself always puts a space between a
  glide and a following word, so they cannot be the user's), both when a selection report arrives and when a
  glide starts; the glide goes in after the glided word with a space, and the browser drops its completion
  because the text no longer continues it: "exam world". No space is kept after the new word for the
  completion. Typing letters still continues the completion ("exam" + "p" keeps "example.com/"), since that
  is the browser's own logic. Reproduced and checked on Firefox 157 on the emulator.

- **Retraining the next-word network: not shipped** (5 Oct, the owner's pick). The network
  (`en_next_word.bin`) was trained before the packs, so it reads their words as unknown and drags technical
  predictions below what the n-grams give alone (27.4% in the strip's three against 28.8%). Two retrains on
  the n-grams' corpus plus the technical documentation (`prep.py --tech`, same recipe: 128/384, 8 epochs,
  about 33 min on the node's card): A with the usual 32,000-word vocabulary, which dropped 658 rare everyday
  words for technical ones, and B with 33,000. In the keyboard's mix, next word in the three:

  | | shipped | A: 32k | B: 33k | D: 33k, docs x3 | E: 36k |
  |---|---|---|---|---|---|
  | everyday, Tatoeba held-out (13,030 words) | 39.3% | 38.5% | 38.9% | 38.7% | 38.1% |
  | everyday, FUTO sentences (19,959) | 32.7% | 31.6% | 32.5% | 32.3% | 32.5% |
  | technical, every word (9,424) | 27.4% | 29.1% | 28.6% | 30.3% | 29.1% |
  | technical, pack words only (302) | 5.0% | 4.3% | 3.0% | 3.3% | 2.3% |
  | FUTO real swipes, glide top-1 | 94.4% | 94.3% | 94.3% | 94.3% | 94.3% |

  A buys 1.7 points on technical text for about 1 on everyday; B is within noise of the shipped network
  everywhere and 1.2 better on technical text; D (the documentation counted three times, about 15% of the
  corpus) is the best on technical text, 2.9 better, for 0.4 to 0.6 on everyday; E (a 36,000-word
  vocabulary) gains nothing over B. None predicts the pack words themselves better (a small sample, and
  the opposite direction). Training is deterministic (a second run of B matched it to the digit), so the A
  to B difference was the vocabulary, not luck. Under the owner's rule (ship accuracy changes only when they
  are clearly better on held-out data), the shipped network stays; D is the one to pick if technical text
  is to be favoured on purpose. Kept: `prep.py --tech`, and `TechBenchmarkTest` now gives the network the
  sentence, as the keyboard does; its earlier technical prediction numbers (18.7% -> 28.8%) were the
  n-grams alone (the keyboard's own went 21.4% -> 27.4% with the n-gram rebuild).

- **Autocorrect looks for more slips when it knows the taps** (5 Oct, the owner's pick from the list of
  next improvements). On TSI's 1,255 real typos, 82 could never be fixed because the word meant was not among
  the six candidates autocorrect weighs: candidates were gathered at one slip for words of four letters or
  fewer and two slips beyond, whatever the taps said, so "yiy" (you), "tbjs" (this), "aew" (are) and
  "shoukdwra" (shoulders) had no candidate. With tap positions, candidates are now gathered at two slips from
  three letters and three slips from six (`Suggester.slipsAllowed`), and autocorrect accepts the same; each
  slip is priced by where the finger landed, and KEEP_SCORE still protects a word meant as typed. Without taps
  (a hardware keyboard, the benchmarks' plain slips) nothing changes. Measured on TSI, taps and the words
  before: typos fixed 75.9% -> 80.6%, made another word 4.3% -> 3.3%, right words changed 0.0% -> 0.0%, words
  meant as typed that the dictionary lacks kept 65.7% -> about 64.6% (the one cost: a rare name or term
  typed right is a little likelier to be corrected away; backspace still undoes it). Two slips from two
  letters gained nothing (the two-letter rule stands); three from seven or eight lost a little. About 3 ms a
  word on the JVM, on the background thread.

- **The word model counts the packs' words** (the owner's question, 5 Oct: weights or a rebuilt model?). The
  word model was counted before the packs existed, so about 450 development and computer words had no counts
  and no context; the pack weights were standing in for missing data. It is now rebuilt with every pack in its
  vocabulary and 186,269 sentences of permissively licensed technical documentation (Python, the Rust book,
  Kotlin, Docker, Kubernetes, the FreeBSD Handbook; no Google-authored text) counted at weight 1 against
  Tatoeba's 2 and Common Voice's 1, about 6% of the words. 2% of the technical sentences are held out
  (heldout_tech.tsv, regenerated, not committed) for `TechBenchmarkTest`. With the counts in, the pack weights
  are a light tie-breaker that keeps the owner's order: names and imported lists 0.9, development 0.85,
  computer terms 0.8 (flat weights measured the same). Measured against the shipped model, same data:

  | | shipped | weight 0 (rebuilt, no docs) | 0.25 | 0.5 | **1 (shipped now)** | 2 |
  |---|---|---|---|---|---|---|
  | FUTO swipes top-1 | 94.4% | 94.4% | 94.3% | 94.4% | 94.4% | 94.4% |
  | TSI typos fixed / made another word | 75.9 / 4.3% | 75.9 / 4.3% | 75.9 / 4.4% | 75.9 / 4.5% | 75.9 / 4.1% | 75.8 / 4.1% |
  | simulated slips fixed | 91.3% | 91.3% | 91.3% | 91.2% | 91.1% | 91.0% |
  | next word in the three (Tatoeba) | 39.3% | 39.3% | 39.2% | 39.3% | 39.3% | 39.3% |
  | technical text: pack words glided top-1 | 69.9% | 73.5% | 85.1% | 85.8% | 88.7% (89.7% light weights) | 89.1% |
  | technical text: every word glided top-1 | 91.7% | 91.8% | 93.1% | 93.7% | 94.5% | 94.9% |
  | technical text: next word in the three | 18.7% | 18.8% | 25.8% | 27.2% | 28.8% | 30.4% |
  | 270 computer terms glided (simulated) | 59.2% | 61.4% | 68.1% | 69.3% | 71.5% (72.5% light) | 72.8% |

  Weight 2 began to cost everyday accuracy (slips 91.0%, taps 75.8%) for little more, so 1. The table's
  prediction rows are the n-gram model alone; as the keyboard mixes it with the next-word network, technical
  next-word hits in the strip's three went from 21.4% to 27.4% (`TechBenchmarkTest`, the network given the
  sentence). The network itself was not retrained here; see "Retraining the next-word network" (5 Oct).

- **Measured on a real phone** (the owner's Pixel 11 Pro XL, 1344x2992 at 480 dpi, signed 0.5.3, 5 Oct):
  the language loads in 83 ms (word lists, 72,441 words with every pack) plus 343 ms (n-grams and the glide
  trie) on the first start after install, against about 5 s on the emulator (R7, closed). Typing a sentence
  of 44 keys: 498 frames, 0.8% janky, median 5 ms, 99th percentile 16 ms, GPU 2 ms at the 99th. Memory
  with the keyboard open over another app: 111 MB PSS (56 MB Java heap, 11 MB graphics). Glide could not be
  measured: the phone tools do not yet send one continuous stroke (BuilderBot #56).

- **Dictionaries in packs** (the owner's design, 4 Oct, after B12: "usb" and other computer terms were
  missing or rare, and typed in lowercase they were corrected away: cpu -> cup, git -> got, aws -> was).
  The word list is now the regular words (`en_words.txt`, 62,394: SCOWL's words, contractions,
  abbreviations and everyday capitalised words up to level 40, such as days, months and nationalities) and
  three packs: brands and names (9,586: SCOWL's rarer capitalised words and proper names, plus
  `tools/packs/names.txt`), development and terminal (`tools/packs/dev.txt`, 315) and computer terms
  (`tools/packs/computer.txt`, 146), the last two written for this project. A word a pack lists leaves the
  regular words only when it is not a common one there (tier 35 or better), so turning a pack off never
  takes "terminal" or "kernel" away. Settings > Dictionaries turns each pack on or off (all on by default) and
  imports the user's own lists (one word per line; CSV first columns and frequency lists work), kept in the
  app's private files.
  - **Priority:** a word's frequency is multiplied by its pack's weight before glide and suggestions rank it:
    regular 1, names and imported lists 0.7, development 0.55, computer terms 0.45 at first (`WordPacks`); 0.9,
    0.85 and 0.8 since the word model counts the packs' words (above). A gentle order, not a wall: a pack word
    still wins when the swipe or the letters clearly say it.
  - **Autocorrect:** still only corrects to common regular words. A development or computer word, or one from
    the user's lists, typed exactly as spelled is kept, and takes its capitals ("cpu" -> "CPU"); without its
    pack it is corrected as before ("cup").
  - **Measured** with all packs on, on the same data as before the split (old list's words only for FUTO):
    FUTO real swipes top-1 94.4% -> 94.4%, top-3 97.3% -> 97.3%; TSI real taps: typos fixed 75.9% -> 75.9%,
    made another word 4.3% -> 4.3%; simulated slips fixed 91.3% -> 91.3%, right words changed 0.0%; next word
    first 24.2% -> 24.2%. On 270 common computer terms: typed then space as meant 239 -> 270 (pid -> pie was
    the last; PID is now in the development pack), simulated glide top-1 48% -> 59%. Short abbreviations
    still lose to an everyday word a key away when the swipe is ambiguous (git -> got, ssd -> sad); that is
    the order asked for, and a word used a few times is learned and rises.
  - Everyday tech words SCOWL files with its rarest (login, username, inbox, screenshot, podcast, wireless,
    emoji) are regular words at tier 35 now (`tools/extra_words.txt` lowers a tier as well as adding words).
  - The built-in word browser lists the packs' words too, labelled; removing a word works the same in any
    of them. Imported lists are not sent anywhere; Export diagnostics has only how many there are and how
    many words they hold.

- **Punctuation takes the place of the space after a word** (B11, the owner's report: a space before
  punctuation after a glided or autocorrected word). The space that ended a word (the space key,
  autocorrect on space, a strip pick, a predicted word, a phrase glide lifted in the space bar) is
  provisional: `. , ! ? ; : )` typed next goes against the word ("the ." becomes "the.") and the space comes
  back in front of the next letter typed ("the. next"), as other Android keyboards do. Quotes are left
  out, since one may open a quotation. Not in code mode or terminals, after a second space or after
  punctuation, nor once the cursor has been moved. In web-address fields the space does not come back, so
  "github" picked from the strip, then ".io", is "github.io".
- **Web-address fields space words again** (the owner, 4 Oct: an address bar is also a search box).
  Strip picks, glides and predictions space words as in any text field, and the double-space period works;
  autocorrect and the lone-i capital stay off so typed addresses are not changed, and `/` keeps the comma's
  place. A glide right after `. / : @ - _ # ? = & ~` joins on without a space, so glided addresses stay whole.
  Email fields keep every rule below. Chrome's address bar asks keyboards for no suggestions, so suggestions
  and glide stay off there whatever this says.
- **Addresses typed exactly** (the owner's report: Firefox's address bar autocorrected and added spaces;
  the spacing part since changed for web-address fields, above). In web-address and email fields there is no autocorrect (the strip still offers words), no "I" for a
  lone i, no space the keyboard adds by itself (around a glide, after a strip pick, before a letter typed
  after a glide, the double-space period) and no next-word suggestions; space itself types a space. A plain
  one-line field whose hint reads like an address bar ("Search or enter address", "Search or type URL",
  "URL", "web address") counts as a web-address field, as one asking for an email counts as an email field.
- **Developer words** (from the same report): toolchain(s), monorepo(s), linter(s), runtimes, Dockerfile,
  changelogs, subcommand(s), codegen, hotfix(es), dropdowns, websocket(s), backends, struct(s) were missing
  and are added at tier 40 (offered and glidable, never autocorrected to).

- **A local crash log** (R31): no crash reporting leaves the phone, so a crash used to leave no trace. The
  app (`DevBoardApp`) records uncaught exceptions in `crash_log.json`: the exception types and stack frames
  of the crash and its causes (30 frames, 12 per cause), never the messages, which can carry text the app was
  handling; at most five distinct crashes, newest first, with how often each happened, and no dates. Export
  diagnostics includes them, so a user can send them by choice. Checked on the emulator with `am crash`.
- **Screen readers** (R25): the keys are drawn on one canvas, so each is also a virtual view for TalkBack
  (`KeyboardAccessibility`, an `ExploreByTouchHelper`): a finger exploring the keyboard hears each key
  (the character, or "Delete", "Shift, caps lock", "Code mode", "Left"...), and lifting it on a key types
  that key (lift-to-type, which TalkBack leaves to the keyboard, as AOSP's keyboard does it), or a double
  tap types the focused key. Lift-to-type acts only while explore-by-touch is on, so a mouse hovering over
  the keyboard types nothing. Glide, long-press rows and swipes are gestures exploration replaces, so they
  are not offered then; the bar's chips, the strip, the panels and the mic are ordinary views with labels.
  Checked with TalkBack on the emulator (typing, Delete, Space, Shift, a double tap typing once).
- **Saving what the keyboard learns** (B10): learned words, tap and glide adaptation, email addresses and the
  clipboard history each save through one `JsonFile`: the new text goes to a temporary file, is synced to
  storage and replaces the old file in one atomic rename, so a crash or a full disk mid-save cannot damage
  it. A file this version cannot parse (damage, or a format a later update changed) is set aside as
  `NAME.unreadable` and the store starts empty beside it, where it used to be overwritten by the next save;
  a save stopped before its rename is recovered from its temporary file. Deleting words, addresses, copies
  or adaptation also discards a set-aside copy, so nothing deleted lingers there; for the same reason no
  backup of the previous version is kept. Formats change only by adding fields with defaults (read with
  `ignoreUnknownKeys`), so no migration step is needed yet. Settings (DataStore) fall back to the defaults
  when their file cannot be read, instead of failing every read, which stopped the keyboard from starting.
- **Long-press row** (the owner's requests): a lowercase letter's row starts with its capital, ahead of the
  corner character and accents, and a letter with none of those still offers its capital (with shift on, the
  row is the capitals of its alternates, as before). Once the finger has reached up into the row, coming back
  down onto the key (0.15 of a key height below the row, which overlaps the key's top 0.35), or going 0.35
  of a key height below where the hold began, highlights nothing; letting go then types the key as a tap
  would. The first entry is highlighted when the row opens, so a hold and lift still picks it.
- **Export diagnostics** (the owner's request, so a user can send what the keyboard has learned about their
  typing when it isn't working well for them): Settings > About > Export diagnostics writes one JSON file
  through the system file picker, never over a network. In it: the app version, the phone model, Android
  version and screen size, every setting (the terminal bars only as "customised or not" and a count, since
  they hold snippets and app names), how much has been learned as counts only (words, new words, pairs, email
  addresses), tap and glide adaptation as numbers per letter (without the saved earlier days, which carry
  dates), and the recorder's glides of prompted words. Left out, and listed in the file under `leftOut`:
  learned words and pairs, email addresses, clipboard history, terminal-bar keys and snippets, app names,
  anything typed.
- **Remembered email addresses** (the owner's request, like other keyboards' address suggestions): what the
  user typed into an email field (`TYPE_TEXT_VARIATION_EMAIL_ADDRESS` or `WEB_EMAIL_ADDRESS`) is kept as the
  field changes and recorded when the field is left; the keyboard keeps a copy as it goes because an app may
  turn the field into another kind of input before the keyboard hears it was left (Contacts does).
  Only text shaped like an address counts, an address the field came with and was not edited is not taken,
  and nothing is taken from password fields or fields with `IME_FLAG_NO_PERSONALIZED_LEARNING`. At most 50,
  the least used going first, in `files/emails.json` (no backups). In an email field the strip offers up to
  three that begin with what is typed back to a space, comma or semicolon, most used first (with nothing
  typed, the most used), raising the strip in Auto mode like next-word predictions; so one name at two
  providers shows both until the provider is typed. A pick replaces what was typed. No offers in
  no-suggestion fields (the standing rule). Settings > Learning and privacy > Remember email addresses (on) turns it
  off; Settings > Learning and privacy > Personal words lists them, to forget one or all. Strip words are cut in the middle, and a
  word alone in the middle slot spans the strip, so a long address keeps its name and its domain.
- **Clipboard chip** (the user's request): text copied in the last three minutes gets a chip in the strip's
  top row (the autofill row, ahead of any autofill chips) while no word is composed: "Paste" and the clip's
  first 28 characters, or dots when the copying app marked it sensitive (Android 13+, as password managers
  do) or the field is a password field. A tap pastes it; a sideways swipe puts it away with the autofill
  chips. A clip pasted or swiped away is not offered again. The clipboard is read only while the keyboard is
  up, when a field opens or the clip changes, and nothing of it is kept or learned. Freshness goes by when
  the keyboard saw the clip change, else by the clip's own timestamp (its clock differs between releases,
  so either is accepted). Terminals get no chip.
- **Enter key**: a glyph for what Enter does, never a word: the return arrow for a new line, a plain Enter,
  Next and Previous and terminals; a magnifier for Search; a straight arrow with the return arrow's chevron
  for Go, Send and Done. Screen readers hear the action ("Search", "Send"). Labels such as "Search" were drawn
  on the key until the user found them too big, then the key always showed the return arrow; on 6 Oct the
  user asked for a glyph per action, with no text.
- **Autofill chips** (R11): the strip asks the autofill service for inline suggestions, styled with the
  bar-chip colour and strip text colours, and shows them in the bar's row (or the suggestions' in Auto mode)
  while no word is composed, so the keyboard's height never changes. They show in password fields too: they
  are the password manager's, drawn and filled by it, and the keyboard neither reads nor learns from them;
  "no suggestions in password fields" is about the keyboard's own words. Each chip is a surface the service
  draws: it keeps the size the platform gives it and goes into a row that is already visible, since a chip
  attached while hidden gives up its surface for good. The chips are centred (the row scrolls when there are
  more than fit), and a sideways swipe carries them with the finger, fading, then past a third of the strip
  (or flung) they slide off and the bar comes back for the field; let go sooner and they spring back (the
  user's request; a swipe down that made them vanish was tried first). A service's chip moves with the row
  but does not fade: its surface is the service's. When the row scrolls, only a swipe on past its end does. A swipe
  that starts on a chip reaches the keyboard too, because the platform hands a drag on a chip back to it. A known limit: the platform asks for the chip style
  once per app screen, and if that happens before the keyboard's window has ever been shown in a fresh
  keyboard process, it cannot draw the chips on that screen; the next screen has them.

Ambiguities were resolved with the simplest sensible option; each is recorded here.

- **applicationId / namespace**: `dev.shebang.devboard`.
- **compileSdk / targetSdk 36** (Android 16). This is the newest platform installed on the build node; SDK 37
  is not present, so the Compose BOM is pinned to 2026.06.01, core-ktx to 1.18.0, lifecycle to 2.10.0 and
  activity-compose to 1.12.4, the newest releases that compile against 36. Bump all five together when
  platform 37 is installed.
- **Toolchain**: Gradle 9.7.1, AGP 9.4.1 with its built-in Kotlin support (no `kotlin-android` plugin),
  Kotlin 2.4.20 compiler plugins for Compose and kotlinx.serialization, JDK 21; two modules, `app` (the
  keyboard) and `voice` (the Shebang Voice add-on). Static analysis is Android Lint, failing on errors, in CI
  and in the build; it reports nothing in `voice` and two untranslated labels in `app` (the app is English
  only), and the Kotlin compiler reports no warnings.
- **Word list**: SCOWL 2020.12.07, `english` + `american` lists (American spelling), size levels 10 to 50 as
  frequency tiers, plus contractions, capitalised words, SCOWL's proper names (brands, products, people) and
  abbreviations written in capitals of three letters or more (and a few two-letter ones people type, such as
  "AI" and "TV"), all up to level 50, and `tools/extra_words.txt`, this project's own short list of words SCOWL
  lacks ("app", "offline", "config", "JSON", "Reddit", "WhatsApp", "McDonald's"). Possessive forms ("ability's")
  are dropped, but the 's contractions of a closed set of pronouns and function words ("it's", "that's",
  "let's") are kept: SCOWL files them among the possessives. 72,074 words, written in the order the app
  searches it so loading skips the sort. Levels 60+ were left out as spell-checker noise.
- **A word the dictionary lacks may be meant as typed** (the owner's request: autocorrect should judge
  whether an unknown word is a slip or intended, without the check mark). A correction of a word the
  dictionary lacks now has to be likely enough to beat keeping it: its score (how common the correction is
  after the words before, times how likely the real taps made that slip, so cleanly hit keys count as
  intent) must reach 2e-8. Measured on TSI's real taps, with each correctly typed phrase word decided as if
  the dictionary lacked it (standing in for names, terms and handles): words meant as typed kept 29.1% before
  and 65.7% now; typos fixed 77.7% to 75.9%, typos turned into another wrong word 8.4% to 4.3% (a wrong
  correction costs more than a typo left), and words in the dictionary still never changed. Thresholds of
  1e-9 to 1e-7 traded these off (43% to 76% kept, 77.4% to 72.8% fixed). An unknown word in capitals ("GPU")
  or with a capital mid-sentence where the keyboard gave none (a name) is always left as typed.
- **"its" or "it's" from the words before** (the owner's request): a word typed without its apostrophe that is
  a word either way ("its", "were", "well", "ill", "cant") becomes the contraction only when, after the two
  words before it, the contraction is at least 20 times likelier. On 923 uses in sentences the model never
  counted (held-out Tatoeba and the FUTO test split), 89.2% come out as meant, against 79.6% with the old rule
  (50 times likelier by frequency alone); 75.4% of the contractions are recovered, and 10 of 557 words meant
  without an apostrophe got one ("its", "were" and "well" never did). Only the words before count: the word
  after is not typed yet, and a word already passed is not changed.
- **Punctuation in a word is on purpose** (the owner's request): a word typed with an apostrophe keeps its
  letters, and only the apostrophe may move ("ca'nt" becomes "can't", "y'all" stays); a word joined to the one
  before by a hyphen, slash, dot, @ or the like with no space ("f-droid", "node.js", "and/or") is not
  autocorrected at all. The strip still offers alternatives. "i'm" still gets its capital (not a correction).
- **Names, brands and abbreviations** (the owner's request: "url, github, mcdonalds, google" were missing):
  the capitalised words to level 50, the proper names and the abbreviations were added after measuring each
  set. On the same 10,000 FUTO swipes glide top-1 went from 91.0% to 90.9%; FUTO swipes whose word the
  dictionary lacked halved (969 to 492 of 10,000 read); on whole FUTO sentences the friction test needed 1.96
  actions per word instead of 2.20 (names are glided instead of tapped out) with 98.8% of sentences exactly
  as meant instead of 99.0%; on TSI, autocorrect fixed 77.7% of typos instead of 78.4%. The brands and
  abbreviations alone cost nothing (78.4%, 2.14 actions per word) but leave out Paris and London, which SCOWL
  files with the first names. Three rules keep names from getting in the way: a word that is also a name
  ranks for autocorrect as the word does ("rich" against the name "Rich"), a name typed in lowercase is
  weighed against the words it is a slip away from ("thar" becomes "that") and otherwise gets its capitals
  ("github" becomes "GitHub"), and Tatoeba's second default name, "Mary", is scaled down like "Tom".
- **Word frequencies and context**: word, word-pair and three-word counts from Tatoeba's English sentences
  (2.0 million sentences; CC BY 2.0 FR), counted twice, and Common Voice's English sentence collection (1.6
  million sentences; CC0), counted once: 43.5 million weighted words, counted only for words in the word list.
  Pairs are kept from a weighted count of 2 (so a Tatoeba pair seen once stays), with the 400 most frequent
  followers of a word; three-word counts only after pairs seen 20 times, followers from a count of 3, the 24
  most frequent. 7.4 MB, up from 1.8 MB for Tatoeba's pairs alone. Smoothing is Witten-Bell: the three-word
  count backs off to the pair, the pair to the unigram, which mixes the real count with a small pseudo-count
  by SCOWL tier so unseen words still rank; what pruning dropped from a context also goes to the lower order
  (without that the three-word model scored worse than pairs alone: perplexity 182 against 178 on held-out
  sentences; with it 104 against 155). The weights were picked on the FUTO test split and the held-out
  sentences, against Tatoeba alone and both corpora at equal weight: Common Voice lifts real swipes from 88.9%
  to 91.0% top-1 (its sentences are closer to what people write than Tatoeba's short lessons), and counting
  Tatoeba twice keeps phrase glides at 91.2% (90.1% at equal weight) at 2 MB more. The FUTO test and dev
  sentences are excluded from the counts. The cost: autocorrect, which ranks by the unigram alone, fixes
  88.5% of slips instead of 89.1%, and the simulator's held-out Tatoeba sentences score a little lower with
  context (95.5% against 96.1%). Tatoeba uses "Tom" as its default name (3%
  of all words); counts involving "tom" are scaled to the level of "john". Punctuation other than . ! ? is
  ignored for context; digits and words outside the list break it. Every sentence whose id ends in 7 modulo
  50 is held out of the counts; 3,000 of them are the benchmark's test sentences.
- **"1,000 most common words" for the harness**: the original harness keeps its first definition (1,000
  tier-10 SCOWL words, fixed seed); the realistic benchmark uses the 1,000 most frequent glide-able words by
  Tatoeba count.
- **Frequency weights per tier**: 10 -> 1.0, 20 -> 0.45, 35 -> 0.18, 40 -> 0.08, 50 -> 0.03, used as pseudo
  counts where a word has no Tatoeba count. Glide and typed suggestions both rank by the language model's
  word probability (Tatoeba counts, these tiers where counts are missing, and the user's own words), so "the"
  outranks "tea" although both are tier 10.
- **Glide parameters after the three-word model** (1 Oct): re-tuned on FUTO's dev split with the new
  model, the search reached 92.2% there (from 91.3%) but 90.7% on the test split against 91.0% for the
  values kept, so the earlier values stay.
- **Emoji and clipboard panels on the terminal bar** (the owner's request: not a key on the keyboard, so the
  keys stay as they are): two bar items, Emoji and Clipboard, first on the default bar and like any other item
  movable, removable and addable again in the bar editor. Each opens a panel in place of the keys, the keys'
  height, with ABC (back to the keys), space and backspace along its bottom (backspace buzzes once per hold).
  The emoji panel lists Unicode's fully-qualified emoji by group (1,911, without skin-tone variants; those the
  phone's font cannot draw are left out), Recent first, with category tabs. The clipboard panel shows the text
  and pictures copied lately, newest first and pinned first: tap to paste, pin to keep, remove one, or Clear
  all but the pinned. Up to 20 copies, unpinned ones for 24 hours, in the app's private files (a picture as
  the keyboard's own copy, up to 5 MB); a copy the copying app marks sensitive (a password manager's) is never
  kept, and only copies made while the keyboard runs are seen. A picture goes into the field through the
  editor's content insertion (`commitContent`, read access granted for that one picture through a
  `FileProvider` that serves only those pictures) where the field accepts its type; elsewhere the keyboard
  says the field takes no pictures. Checked on the emulator with a copied test card (`ClipboardImageTest`,
  `-e clipimage 1`), and inserting into an app that takes pictures works on the owner's phone (3 Oct). Both bar items draw original single-colour glyphs, like the mic.
- **A next-word model** (the owner's request to use the GPU for suggestions too): an LSTM over words (32,000
  words, 128-wide word table shared by input and output, 384 units, 5M weights; 6.3 MB with the word table
  in 8 bits, which cost nothing measurable) reads the whole sentence before the cursor, where the n-grams read
  two words. Trained on the n-grams' Tatoeba and Common Voice sentences plus English Wikinews (5.5 million
  words, CC BY 2.5): with Wikinews the same model was better on both held-out sets, while the n-grams gained
  nothing from it and were left as they were. The n-grams stay, mixed in, because they carry the user's own
  words and pairs. Suggestions after a space rank both models' best words by 0.5 n-gram cost + 0.5 next-word
  cost (chosen on FUTO's dev sentences): next word among the three 36.1% to 39.3% on Tatoeba's held-out
  sentences and 28.7% to 32.7% on FUTO's test sentences, first 21.9% to 24.2% and 16.3% to 19.4%. A glide's
  first word gets 0.5 times its next-word cost (chosen on the dev split): FUTO test top-1 93.7% to 94.4%
  (115 fixed, 51 broken in the candidates' sign test, p < 1e-6), words glided on in sentences 95.3% to
  95.6%, the friction test's right first time 95.2% to 95.5%. The model reads the sentence while the finger
  is still moving, so lifting waits for nothing: 8.6 ms median after lift on the emulator (21 glides). A
  larger version (10M weights, 20 MB) was no better at glide. The app grows from 16 to 22 MB; language
  loading takes 0.5 to 1.2 s on the emulator (2.4 s on the first start after installing). Plain Kotlin,
  checked against PyTorch (`NextWordModelTest`); a word the model does not know gets its unknown word's
  share less a little, never nothing.
- **A learned glide model** (the owner's request to use the GPU): a small network (a convolution and two
  bidirectional GRU layers, 138k weights, 276 KB as half floats) reads a glide point by point and says how
  likely each key is meant there; a word's model cost is how unlikely its keys are given the whole stroke
  (CTC). Trained on 909k swipes of FUTO's training split (12 passes, 15 minutes on the RTX 3070 Ti). It does
  not replace the decoder: once the finger lifts, the decoder's 16 best candidates get 0.75 times the model's
  cost added to their own (0.75 chosen on the dev split), so the model reorders what the decoder found, and
  the dictionary, the word context and the user's aim still count. On FUTO's test split (10,000 swipes,
  never seen in training or tuning) top-1 went from 91.0% to 93.7% through the app's own Kotlin code
  (sign test on the scored candidates: 341 fixed, 55 broken, p < 1e-50); words glided on in sentences
  92.7% to 95.3%; in the friction test glided words right first time 92.4% to 95.1% and those only fixable
  by typing halved. The simulator's synthetic strokes score lower with it (91.2% to 89.2% alone, 95.3% to
  94.8% with context), as expected of a model of real fingers reading drawn ones; real swipes decide. A
  larger version (492k weights) scored 94.1% but took more than twice as long: 28 ms median after lift on
  the emulator against 12 ms, so the small one ships. Written in plain Kotlin (no machine-learning library),
  checked against PyTorch's outputs; only whole-word strokes are read (not a phrase's words, whose strokes
  run into the space bar). Learning a user's aim still aligns strokes without it.
- **Looser along the stroke at turns** (from the owner's question about overshooting): at a letter where the
  stroke turns back, real fingers stop short along the way they came (FUTO dev: 0.16 key widths on average,
  spread 0.27 along against 0.20 across), so at a turn the decoder allows twice the spread along the
  direction of travel. Tuned on FUTO's dev split (2x to 3x all scored alike; expecting the finger short by a
  set amount did not help), then checked once on the test split: top-1 90.6% to 91.0% on 10,000 swipes,
  54 swipes fixed and 17 broken (sign test p < 0.0001); the friction test's glided words right first time
  92.0% to 92.4%. The simulator's strokes, whose noise is the same every way, dip 0.1 to 0.3 points; decoding
  costs 11% more time. Learning a user's aim still aligns strokes without it, so what is learned is where the
  finger went. Other habits measured (the arc of each person's strokes, starting late, lifting early) stay
  research on roadmap R20 until one is as clearly better.
- **Glide decoder**: the streaming decoder replaced the whole-word SHARK2 decoder in the app, because it is
  far more accurate on realistic strokes (see [glide-and-learning.md](glide-and-learning.md)) and needs no wait after lift. The spec's
  ideal-path LRU cache has no counterpart any more: per-geometry work is one table of states per tree node,
  rebuilt when the key geometry version changes (rotation, height, layout). Parameters, in key pitches:
  resampling 0.25, location sigma 0.84 at letters and 1.125 between them, 0.40 at the first touch, first
  letters within 1.6, stay 0.4, skip 0.2625, early lift 1.8 per state, slowness weight 1.0 with bias 1.0,
  turning weight 0.5, bigram weight 0.75, lookahead 0.5, beam 10 cost units and 3,000 hypotheses (three
  times wider when a word finds no candidate), 48 candidates re-aligned, 16 kept per word. Tuned on real
  swipes (the FUTO dataset's dev split, see [glide-and-learning.md](glide-and-learning.md)); a second pass from these values found nothing
  better. The earlier values (sigma 0.42 and 0.45, stay 0.8, skip 0.35, early lift 0.8, bias 0.5, turning 0,
  bigram 1.0) were tuned on the simulator and scored 80.9% on real swipes against 89.0% after tuning (91.0%
  with the three-word model, whose context weight kept the tuned 0.75). The cost: with
  no context a perfectly drawn "hello" now reads "help" first ("hello" second), because matching is loose
  enough for real fingers; words that share a path ("of" and "off", "to" and "too") were always settled by
  frequency and context.
- **When nothing fits**: after the wider retry, the decoder falls back to the candidates the preview last
  showed rather than drop the gesture; one backspace removes the result.
- **Whose glides tune the decoder** (the user's decision): the shipped parameters are tuned on the FUTO
  dataset only. Glides recorded with **Settings > Typing and glide > Record glides** (by the author or sent in by users as
  exported `.jsonl`) are replayed by `RecordedGlidesTest` to measure, never to tune: a trial search on
  1,058 real swipes treated as one person's recordings gained 2.6 points on that person's held-back words
  and lost 1.1 on FUTO's test split. A person's own habits are learned on their phone by the glide
  adaptation, with its daily limits and snapshots.
- **Check mark before autocorrect** (the user's request, after Samsung's keyboard): while a word is typed
  that space would autocorrect, the strip shows the change ahead of time, in the middle in bold accent,
  with the word as typed on the left behind a check mark and another candidate on the right. The decision
  is worked out with the suggestions, under the same conditions space uses (autocorrect on, not code-like,
  not a word that stands elsewhere in the text, not one kept before). Tapping the check mark writes the
  word as typed with a space, and autocorrect leaves that word alone for the rest of the field. With
  autocorrect off the strip is as before.
- **Typed words ranked by the words before** (R13): the strip's suggestions and autocorrect weigh each
  candidate by the three-word model (mixed with the user's own word pairs) at 0.75 against how common the
  word is overall at 0.25, as glide does, so "haie" after "cut my" becomes "hair" rather than "have" and
  "vook" after "she can" becomes "cook" rather than "book". Weights of 0, 0.5, 0.75 and 1 fixed 88.5%,
  93.9%, 94.3% and 94.5% of synthetic slips, and 77.0%, 77.7%, 77.7% and 77.5% of TSI's real-tap typos;
  0.75 is the best on real taps. A word the dictionary knows is still never changed, and nothing changes
  an earlier typed word: correcting real words by context ("if" for "of") was considered and left out at
  the user's request.
- **Keys weigh the next letter's odds**: on top of where the finger landed, a tap on a letter key weighs how
  likely each letter is next: the dictionary words that start with what has been typed, each weighted by
  the three-word model with the words before (as autocorrect does), summed by their next letter, with 10%
  of the odds spread evenly so words the dictionary lacks can still be typed (floors of 1%, 2%, 5%, 10% and
  20% gave 97.4%, 97.4%, 97.3%, 97.2% and 97.0% of words right, and 90.4%, 91.6%, 94.0%, 95.2% and 95.2% of
  the words the dictionary lacks; 10% gives up a little on common words for names and code). Worked out in the background
  after each edit (0.4 ms per letter on the JVM) and cleared at once on every edit, so a tap never uses odds
  for another prefix. Only in plain text fields outside code mode: not in password, email, URL, number or
  terminal fields. On TSI's phrase words with each person's learned offsets: letters typed as meant 97.0%
  without the odds, 99.1% with word frequency alone, 99.3% with the words before; words typed right 87.9%,
  96.6% and 97.3% (TSI's own language model's letter odds give 95.4%). Of the 83 words the dictionary lacks,
  91.6% came out right without the odds and 94.0% with them. Weights of 0.5, 1, 1.5 and 2 against the tap
  gave 95.9%, 97.3%, 96.5% and 94.4% of words; 1 it is.
- **Thumbs that miss the space bar get a space** (the user's request): on TSI, 10.7% of taps meant for space
  land on the letters above it (thumbs land about 12 dp above the bar's middle), while letters almost never
  land on the bar (1 of 6,074). So a tap that comes down low on a letter just above the bar is weighed
  between that letter and the bar: the bar as where its taps fall (anywhere across it; down, a 13.8 dp spread
  around a point 12.3 dp above its middle) against the letter's tap model, each with its odds, where the
  bar's are the chance that what has been typed is the whole word (the same dictionary and model sums as
  the letter odds, 18% when nothing is known). On TSI's 9,854 phrase taps that landed on the bottom row or
  the bar, taps meant for space typed as space went from 90.7% to 99.8% and letters turned into spaces from
  1 to 15 (0.3%), 26 wrong in all against 513 (where taps land alone, without the word: 98.6%, 47, 123).
  Leans of 8 to 16 dp and spreads of 11 to 17 dp all gave 23 to 40 wrong. A tap above the letter's middle
  stays the letter however finished the word looks, a tap on the bar always stays a space, and it is
  decided when the tap ends, so a glide can still start on those letters. Plain text fields only, like the
  letter odds.
- **Keys follow where the user taps** (R14): a touch on a letter key types the letter whose usual landing
  spot is nearest: its centre nudged by the overall lean and this user's learned offsets (the same tap
  adaptation as R12, capped at 0.35 of a key). Other keys go by their drawn edges, and the key preview
  shows the letter that will be typed. Prompted by a friend's recording whose typos were almost all the
  key to the left of the one meant. On TSI's phrase words, replayed per person with the offsets learned as
  they type (from words that came out right, a day per task block): letters typed as meant 94.9% by drawn
  edges, 95.5% after the overall lean, 97.0% with each person's offsets; words typed right 81.2%, 82.8% and
  87.9%. This helps with autocorrect off too.
- **Autocorrect by where the taps landed** (R12): each typed letter keeps where its tap came down, and a
  wrong letter costs by how much less likely that tap was meant for the word's letter than for the key it
  hit, in place of a flat cost for neighbouring keys. Taps scatter around where a key is aimed at with a
  10.2 dp spread, 2.2 dp left of and 2.0 dp above its centre: fitted on the TSI tap dataset (CC BY 4.0;
  37,022 letter taps by 16 people; 94.2% land nearest the key meant). The overall lean is used rather than
  TSI's per-key one, which belongs to its phone's layout; each user's own lean per key is learned on the
  phone from words typed right and kept (not from corrected ones), with the glide adaptation's daily limit,
  clipped pulls and 14 days of snapshots, in its own file, under its own setting. Candidates rank by the
  same cost when the taps are known, and words of four letters or more may then be two slips away. On TSI's
  6,338 phrase words typed as the keys nearest their first taps (1,244 typos), autocorrect fixes 77.0%
  instead of 71.0%, makes another word of 9.2% instead of 11.3%, and changes none of the words typed right.
  Of the typos it leaves, 86 are themselves words (left alone by design) and 129 lack
  the word meant among the six candidates.
- **Fixing the word before** (the user's request, after the in-field design below): a glide may fix the
  glided word right before it, and only that one, when the decoder reads the pair otherwise by its margin
  (2.0 cost units); only while that word stands exactly as it went in, nothing has been typed since, and it
  was not picked from the strip. It is rewritten with its capitals, learned as it ends up without its
  stroke offsets, and tapping it offers the old word back. Gliding 400 FUTO sentences on without fixing
  anything (`GlideOnTest`), words right at the end go from 91.9% to 92.8%: 34 fixed, 1 broken. Margins of 3,
  4 and 6 broke none but fixed 14, 12 and 3. In `FrictionTest`, where every misread is fixed at once, the
  fixing can only change words already right: 2 of 400 sentences end with one wrong word (98.5% exact,
  99.0% without). Setting: Fix the last glided word. Only when the new pair has been seen (in the corpora
  or the user's own pairs): after a word as rare as "dirk" nothing is known about what follows, so any next
  word looks as likely there as anywhere, and on a friend's phone "to work" became "to dirk" when "pretty"
  came next. With that check, gliding on fixes 33 and breaks 1, and `FrictionTest` is back to 99.0%.
- **Redoing a word in the field** (changed at the user's request, after a preview row was tried): the
  keyboard does not rewrite text on its own beyond fixing the word before (above). An earlier design rewrote up to four glided words in place when
  a later glide made another reading likelier, which changed text the user had already seen go in. A
  preview row that held glided words for two seconds before they went in came next; it grew into a second
  text field, and since Android cuts a field's connection before the keyboard hears the user tapped
  another field, anything still in it was lost on a field switch unless it was mirrored into the field
  anyway. Now glides go straight in and the user points at the word to redo: a cursor strictly inside a
  word, or one selected word, placed by the user. Selection reports within 600 ms of the keyboard's own
  edit are taken as its own, so the keyboard's cursor never targets. A cursor at a word's edge targets
  nothing, because that is where a tap between words lands. The targeted word is underlined with a
  composing region; the replacement is checked against the text around the cursor first, and goes in
  with the old word's capitals. Glided words are not learned right away (see the learned user
  dictionary), so a glide redone is not learned as it was; the correction teaches the adaptation instead.
- **Learned user dictionary** (out of scope for v1, added at the user's request): on the phone only, in
  `personal_words.json` in the app's private files, written atomically when the keyboard hides. A word is
  learned when it is final (typed words on commit; a glided word once eight more glided words follow it
  or the field changes, so backspace, a strip swap, redoing it, or backing up to it a few words later and
  changing it are not learned as the wrong word: the owner usually notices a wrong glide only after the
  next word, and learning it then made the same mistake likelier each time, its word, its pairs and its
  stroke alike).
  Learnable: 2 to 32 letters with apostrophes or inner hyphens, nothing with digits. Never learned from
  password, number, email, URL, terminal or no-suggestion fields, or fields with
  `IME_FLAG_NO_PERSONALIZED_LEARNING`. New words join after 2 uses. At most 5,000 words and 20,000 pairs;
  the least used, weighted by a 60-day half-life, are evicted first. Capitals: "GitHub" and "NASA" keep
  theirs; "Tokyo" keeps its capital only when used mid-sentence. The vocabulary is rebuilt in the
  background when the keyboard hides after a new word became known (or 50 uses since the last build), and
  the rebuilt model is swapped in only when no glide is in flight. Setting: Learn words
  I type (on).
- **Glide adaptation**: per-letter offsets in key pitches, a running mean of where kept glides passed each
  letter, capped at 200 observations per letter and 800 overall so it keeps following the user slowly,
  shrunk toward the overall lean with a weight of 5 observations, at most 0.35 key from the centre; single
  points more than 0.8 key off are ignored. Corrections count twice, and only when the re-aligned stroke
  passed within 0.4 key of the meant word's letters on average: typing a different word over a glide is a
  change of mind, not a mis-glide. In `glide_adaptation.json`, with the glide and correction counts.
  Setting: Adapt glide to my swiping (on).
- **A bad day does no lasting harm** (asked for by the user: a night of drunk gliding must not ruin the
  tuning): a glide that strays more than 0.45 key from its letters on average teaches nothing; each
  observation's pull on an estimate is clipped to 0.25 key before the 1/n step; only 400 letter
  observations (about 80 words) count per day. In `GlideAdaptationTest` a night of 1,000 sloppy,
  uncorrected glides after ten sober days moves no key more than 0.042 of a key and leaves the next
  morning's accuracy unchanged (91.3% both). The state at the start of each of the last 14 days is kept, in
  `glide_adaptation.json` and, for learned words, as `personal_words.day-N.json` beside the vocabulary;
  Settings > Learning and privacy > Personal words > Undo recent learning restores both to the start of a chosen day. Deleting a
  word rewrites the kept days without it, and deleting everything deletes them, so going back never
  brings a deleted word back.
- **Android's personal dictionary**: read through `UserDictionary.Words` when the language loads, words of
  English or no locale, frequency 1 to 255 mapped to a use count; the keyboard never writes to it.
- **Phrase gliding**: off by default. A dip counts below the middle of the space bar or after 150 ms there,
  so grazing it on the way to c, v, b or n does not. Travel to and from the space bar is free (swept 0 to
  0.3 per point with the tuned location spread; 0 is best, 89.4%, and the next word may still only start
  within its first 40 points); treating it as letters got 18.4% of words right.
- **Glide threading**: one decoder thread per keyboard process, previews at most every 40 ms and only when
  the words change; results carry the glide's id so a late result for an abandoned glide is ignored. A
  glide owns the keyboard until it ends: other fingers are ignored.
- **Text-mode bottom row**: `#!` 1.25, `,` 1, space (flex), `.` 1, enter 1.25 units. Email and URL fields
  replace `,`: an email field with `@` in its place (the owner's request; long-press for `_ - + , & # %`, the
  comma kept there for fields that take several addresses), a web-address field with `/` and `@`; the space
  key absorbs any width difference so rows always sum to 10 units. A plain one-line text field whose hint,
  label or name says "email" or "e-mail" is taken as an email field too (native apps pass a text field's
  hint to the keyboard); a web page's text box says nothing but its type, so only `type="email"` counts
  there.
- **Numeric pad**: a 4-column pad (digits, backspace, `-`, `.`, `,`/`+` for phone, `#!`, enter) with
  long-press alternates for `+ * / # ( ) : ;`. Number, phone and date fields all use it.
- **Code mode layout** (the owner's report: "?" was where muscle memory did not look): no study says where
  people expect symbols on a phone, so the rows follow the common phone symbol page, which is where thumbs
  look, and the extras code needs take the fifth row. Counted in prose (Tatoeba and Common Voice) the symbols
  are `.` 64%, `'` 17%, `,` 7%, `?` 6%; in code (this project's sources) `.` 16%, `(` `)` 12% each, `=` 9%,
  `,` 7%, `-` 6%, while `%` `^` `` ` `` `~` are almost never typed, so `%` and `^` were the two put on a hold.
- **Code mode height**: every mode is exactly as tall as text mode (with its number row when that is on), so
  switching to code mode or a number pad never moves the strip or the app above (the owner disliked the
  jump); code mode's five rows share that height, 80% of a text row each (100% with the number row on).
- **Mode persistence**: the text/code choice persists across fields; numeric fields force the numeric pad
  while in text mode.
- **Suggestion strip order**: the typed word on the left (when it is not itself a suggestion), the best
  candidate in the middle, the runner-up on the right. The best *prefix completion* always leads; corrections
  never displace it.
- **Autocorrect** (on space, and on sentence punctuation; on enter and a following glide when the suggestions
  are for the word) leaves a dictionary word alone, except one typed without the apostrophe of a contraction
  at least 20 times likelier after the two words before it (see "its" or "it's" above). Otherwise the
  most likely of the six suggestions wins, among common words (tier 35 or better, or used by the user) within
  one slip (two from six letters): frequency times exp(-6 x slip cost) times 0.35 for a wrong first letter.
  Slip costs follow how fingers miss on QWERTY: a skipped apostrophe 0.2, one of a double letter dropped 0.4,
  a neighbouring key, two letters swapped or a letter doubled 0.5, another letter dropped 0.8, anything else
  1.0. Two-letter words are only corrected by a letter they dropped, so "js" and "ui" stay. Backspace right
  after an autocorrect puts back what was typed, and that word is not corrected again in the field. Later,
  backspacing back to the end of a corrected word (the last 16 in the field, found by the 32 characters
  before them, so only that word and not the same word elsewhere) leaves it as corrected and the strip
  offers the words it offered before the correction (what was typed, the correction, and the other
  suggestion for what was typed, kept with the correction), without the check mark, which only shows when
  space would change the word; picking what was typed keeps it from autocorrect in the field. When
  the suggestions are not for the word yet (a quick space), the correction is worked out in the background
  and applied if the word and space still stand as typed. On 7,000 one-slip typos of held-out words
  (`AutocorrectBenchmarkTest`; the slips are synthetic, of the kinds the costs describe), each with the
  two words before it: 94.6% fixed, 4.3% changed to another word, 1.1% left alone; no correctly typed word
  changed (slip weight 8; it was 6, which gave 94.3% and 4.7%, and on TSI's real taps 77.7% against 78.4%
  now; weights from 3 to 10 never changed a correct word). Ranked by how common words are overall, without the words before: 88.5%, 9.9% and 1.6%. Before: 58.4% fixed, because autocorrect looked only at the first suggestion
  and gave up whenever a typo was also the start of some rare word ("helo" starts "helot"). Setting:
  Autocorrect, on by default since a friend's recording showed every typo left in (it was off by default
  until then, with no reason recorded). A word that begins an identifier in the text around ("max" of
  "maxRetries") is never autocorrected, so the identifier keeps its place in the strip.
- **Walking back with backspace**: when backspace removes the space or punctuation after a word, that word
  becomes the composing word again (underlined) and the strip offers what else it could be: its runners-up
  if it was glided lately, suggestions for it otherwise. A strip pick or a glide replaces it (a correction,
  with the old stroke re-aligned when it was glided), typing goes on with it, and backspace deletes its
  letters and then reopens the word before. Space leaves it as it was, without autocorrect or learning it
  again. A word glued to digits or symbols before it ("x86") is not reopened. Tapping the strip gives the
  same feedback as a key.
- **The pronoun I**: "i", "i'm", "i'd", "i'll" and "i've" typed on their own get a capital as the word ends,
  with auto-capitalisation on, whether or not autocorrect is.
- **Glide commit** adds a leading space unless at the field start or after whitespace or `( [ { <`; no
  trailing space, except after a phrase stroke that lifts inside the space bar. Backspace right after a
  glide deletes everything that glide wrote (all words of a phrase stroke; the leading space stays). The strip
  offers alternatives for the glide's last word.
- **Glide recorder**: prompts the 1,000 most frequent glide-able words in random order on a copy of the text
  keyboard sized like the real one. Only prompted words are recorded, in the app's private files; nothing
  leaves the phone unless exported through the system file picker. The trace keeps the letter key centres
  so a benchmark can replay it on the geometry it was made on.
- **Key preview and alternates** are drawn by one overlay view inside the IME window rather than a
  `PopupWindow`: creating a window per tap stalled the main thread for hundreds of milliseconds on the
  emulator. The popup sits over the upper third of its key so the top row's popup fits under the strip.
- **Caps-mode queries** (`getCursorCapsMode`, an IPC) run only at word boundaries, never after a letter that is
  still being composed. Autocorrect reuses the candidates the background thread already produced for the
  word, and never scans the dictionary on the main thread.
- **Backspace repeat**: 380 ms initial delay, then 80 ms shrinking by 15% per tick to 25 ms. Held for a
  second (the owner's request; setting Hold backspace for whole words, on), it deletes a whole word, with
  the spaces after it, every 150 ms: a little faster than characters at their quickest, and letting go
  leaves a word's edge. Password and terminal fields, where the words cannot be read, keep deleting
  characters.
  Arrows and Del repeat the same way on the bar and in code mode.
- **Sticky modifiers**: tap = one-shot, second tap within 350 ms = locked, tap while locked = off.
  `KeySender` brackets each key with the modifier keys' own down/up events so apps tracking modifiers see a
  consistent stream. Bar keys with their own modifiers (`^C`) add the sticky ones on top.
- **Shift + letter on the main keyboard** types the capital as text; Ctrl/Alt/Meta + a main key becomes a
  `KeyEvent` using the character's US keycode (adding Shift meta for shifted symbols such as `_`).
- **TYPE_NULL fields**: letters and symbols are committed as text, Backspace and Enter as `KeyEvent`s.
- **Enter**: newline when the field sets `IME_FLAG_NO_ENTER_ACTION`, or is multiline and names no action;
  otherwise `performEditorAction` for Go/Search/Send/Next/Done/Previous; a plain Enter `KeyEvent` when the
  action is none/unspecified or the field is a terminal. This is Android's rule as LatinIME and Gboard follow
  it (5 Oct, B14): the first version gave every multiline field a newline, which made Enter add a second line
  in the Play Store's search box, a Compose field that is multiline and asks for Search. TextView adds
  `IME_FLAG_NO_ENTER_ACTION` to every multiline EditText itself, so message boxes still get their newline.
- **Permissions**: the merged manifest declares `VIBRATE` and nothing else. AndroidX Core's automatic
  `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` is removed with `tools:node="remove"`; no code here or in the
  Compose/DataStore dependencies registers a runtime receiver through `ContextCompat`. If a future dependency
  does, it will fail loudly on Android 12 and older and this removal must go.
- **Theme colours**: the Wallpaper theme takes Material 3 dynamic colour from `android.R.color.system_*` on
  Android 12+; every other theme is an original fixed palette (see Themes, below).
- **A look of its own** (asked for by the user: it should not look like a copy of Gboard): the keys stay
  where they were, but each is a keycap, a face raised above an edge in a deeper shade that a press sinks
  onto; the glyphs are original and terminal-flavoured (backspace a chevron erasing toward a bar cursor,
  return a bent arrow with an open chevron head, shift a caret that gains an underline while on and doubles for caps lock); and the
  space bar carries a small cursor mark. The default is no longer the system's wallpaper colours (the look
  the stock keyboard wears) but Auto, which follows the system between the original Night and Day.
- **Themes**: Auto, Wallpaper (the system palette on Android 12+, Auto before) and twelve original palettes
  with original names: Night, Day, Phosphor, Amber, Deep Sea, Ember, Orchid, Forest, Paper, Glacier, Sand,
  High Contrast. Each is the same set of tokens (`Palettes`); keycap edges are derived from the key colours.
  Settings > Appearance picks one from a row of swatches drawn in its own colours, and the setup and
  settings screens wear it too. This replaces the System/Light/Dark choice and the Dynamic color switch.
- **Sounds**: the system's own key-click effects via `AudioManager.playSoundEffect`, for every key and button
  that clicks; no bundled audio. Generated sounds of the keyboard's own were tried (3 Oct) and the owner
  chose the stock system sounds.
- **Haptics**: `VibrationEffect.createOneShot` at 8/12/18 ms and amplitude 60/140/255 for light/medium/strong.
- **Bar editor**: reorder by dragging an item's handle (R3, replacing up/down buttons). The lifted row is
  drawn under the finger wherever the list has laid it out, so a swap never makes it jump; the others slide
  to their places; held within 72 dp of the top or bottom edge, the list scrolls, faster nearer the edge;
  the order is saved when the finger lifts. Items keep their ids across saves, so the list never takes one
  row for another. Move up and Move down are accessibility actions for TalkBack; remove, add key/modifier/snippet, import/export JSON through the system document
  picker. Import validates the JSON and rejects unknown keycodes or item types.
- **Build order**: the four phases were built in one pass because the service integrates the bar, dictionary
  and glide from the start; the git history groups the work by layer (core logic, IME and UI, docs) with each
  commit building.
- **Language load time**: 0.5 to 1.2 s on the API 36 emulator, 2.4 s on the first start after installing
  (not yet compiled ahead of time); the keyboard appears at once and glide starts working when the language
  is in. Still to be measured on a phone (R7).
- **Field compatibility tests on a device** (R33, 6 Oct): `FieldCompatibilityTest` types through the real
  keyboard into real fields: multi-line and single-line EditTexts (search, web address, email, password,
  number), Compose fields (multi-line asking for Search, and plain), a WebView search form and textarea, and a
  `TYPE_NULL` view standing in for a terminal. It checks what the app received (text, editor actions, a
  terminal's key events, no composing in a password field) and the Enter glyph. Choices it rests on:
  - The fields live in `FieldTestActivity`, in `src/debug` so release builds do not carry it, and in a process
    of its own (`:fields`). In the keyboard's process a WebView's field deadlocked against the keyboard (the
    app stopped responding and a letter went missing), and real apps are always in another process.
  - Keys are tapped through `DevBoardService.tapForTest`, the entry the keyboard view calls on a tap, so the
    service, the controller and the app's InputConnection are all real; how a finger becomes a tap is R26's.
    The service exposes a few read-only views for this (`running`, `fieldForTest`, `keysForTest`, ...).
  - The field focuses itself and asks for the keyboard when its window first has focus, as an app whose field
    opens focused does. Taps from the instrumentation (its pointer calls, an injected MotionEvent, the shell's
    `input tap`) did not reach the field while it ran.
  - The activity writes what its field holds to `files/fieldtest/state.json`, which the test reads.
  - The web page turns autocapitalize off; Chrome otherwise asks for sentence capitals.
  Putting the old Enter rule back makes the Compose search test fail, so it guards B14. It runs on an emulator
  (`./gradlew :app:connectedDebugAndroidTest`) and selects Shebang DevBoard as the keyboard. CI runs it too
  (R38): the `device-tests` job boots an API 36 google_apis x86_64 emulator on the runner's KVM with
  reactivecircus/android-emulator-runner. Both CI jobs name `ubuntu-24.04` rather than `ubuntu-latest`, which
  moves to Ubuntu 26 from 19 Oct 2026; move it on purpose.
- **Two words run together** (6 Oct, the owner's ask: "ataco" should offer "a taco"): when a typed word is not
  in the dictionary, `Suggester` tries every cut into two common words (tier 35 or better, or used by the user;
  a one-letter part only "a" or "i") and scores each as the first word after the words before times the second
  after the first, times the price of the missed space as a slip (`SPLIT_COST`). The best cut is offered on the
  strip; autocorrect makes it on space when it beats every one-word correction and clears `SPLIT_KEEP`, the
  guard for a word typed on purpose. A split pick is learned as its two words. Measured by
  `JoinedWordsBenchmarkTest`: neighbouring words of the held-out Tatoeba sentences run together, and the packs'
  names and terms decided against the regular words alone, as words typed on purpose the dictionary lacks; scored
  as the keyboard scores typed words (slip costs, tap positions unknown). Tuned on the half of sentences whose id
  has an even tens digit, checked once on the other half:

  | Test half (7,131 joined pairs, 4,578 words meant as typed) | Split right on space | Made another word | Offered on the strip | Meant words split |
  |---|---|---|---|---|
  | Before | 0% | 12.1% | 0% | 0% |
  | Cost 0.25, keep 1e-7 (shipped) | 81.4% | 0.4% | 99.2% | 0.9% |

  On the dev half: cost 0 splits 94% but 3.4% of meant words; cost 0.5, 78.8% and 0.6%. The meant words split are
  mostly lowercase names and terms the packs hold ("justin", "frontend", "readme"), so they stay whole while
  the packs are on. The TSI tap benchmark did not move (typos fixed 80.6%, made another word 3.3%, right words
  changed 0%, words meant as typed kept 64.0%, with and without splitting). A rare second word stays on the
  strip only: "ataco" after "i want" offers "a taco" first and keeps "ataco" on space. All 3,000 held-out
  sentences were scored once, at the first settings tried (cost 1.0), before the halves were fixed; no choice
  was made from it.
- **Recent fields in diagnostics** (R35, 6 Oct): `RecentFields` keeps the last 10 fields the keyboard opened in,
  in memory only: each one's package name, input type and IME options (raw and decoded into names), and how
  `FieldInfo` read it (variant, multi-line, Enter as newline, key event or action, the Enter glyph, composing,
  learning). Never the text, the hint or the label. Export diagnostics adds them only when Include recent fields
  is on for that export; the switch is not saved, so it is off each time the About page opens. With it on, the
  file's `leftOut` says app names are included for those fields. Why: B14 had to be diagnosed by guessing the
  Play Store's EditorInfo; a user's export now shows it. Package names are the one identifying thing the export
  can hold, hence opt-in per export, in memory only, and named in the policy.
- **Backspace and space swipes stay in their row** (B16, 6 Oct): a glide whose first touch landed on backspace
  (beside the m) and headed up-left into the letters became the swipe that deletes whole words, highlighting
  and deleting about one word per key width travelled. Now a touch that began on backspace or the space bar
  and strays more than 0.6 of a row up or down is taken as a glide that started off its first letter: the swipe
  ends, anything it highlighted is put back, and letting go does nothing (the glide itself is not typed; the
  touch did not start on a letter). A level swipe still deletes words and still moves the cursor. The space-bar
  slide selects only with shift the user turned on, not the automatic capital at a sentence start: that
  selected the character before the cursor on a one-step slide (a longer slide dropped the automatic shift and
  the next plain step collapsed it, so it was never the cause of the lost text). Device tests in
  FieldCompatibilityTest drive the keyboard view with real touch events for all three. Without the fix the
  backspace test turned "one two three four five six" into "one two", and the space test left one character
  selected.
- **Web fields that ask for no autocorrect are typed exactly** (B17, 6 Oct): the owner's tmux in a browser
  "screws up a lot". Reproduced in Firefox 157 with an xterm.js 5.5 page logging what the terminal passes to
  the shell: backspacing into a word sent it again ("cat", space, two backspaces, "r" gave "cacar"), a full stop
  after a space ate the space ("git add ." would be "git add."), and autocorrect ran. xterm.js types through a
  hidden textarea marked autocorrect=off and mirrors every edit to the shell, where nothing can be taken back.
  Firefox reports it as text, WEB_EDIT_TEXT, with TYPE_TEXT_FLAG_AUTO_CORRECT off (0x400a1; Chrome's WebView
  0x200a1); a plain textarea (0x4c0a1) and a text input (0x480a1) have the flag. `FieldInfo.exact` is a
  WEB_EDIT_TEXT field without that flag. Android's own convention there is no autocorrect; the rest follows
  from how xterm.js reads its textarea (its source: a finished composition is sent whole; a key press is acted
  on at once; any other change is noticed by a zero-delay timer, reported as one backspace however much went,
  and dropped if the next composition has begun). In an exact field the keyboard:
  - does not autocorrect, split joined words, fix contractions or capitalise "i";
  - never rewrites what is written: no reopening a word on backspace or on typing at its end, no target on a
    tapped word, no punctuation swap, no double-space full stop, no fixing the previous glide, no bracket pairs;
  - ends a typed word as one edit: the word and what follows committed together, or the word finished in
    place. Firefox passes a one-character commit on to the page as a key press as well, so a one-letter word
    committed on its own arrived twice;
  - sends characters typed outside a word (space, punctuation, digits, symbols) and Enter as key presses
    (`CharKeyCodes`), which the terminal acts on at once. As text they wait for the timer, and a quick Enter
    beat it: of 15 lines typed at the test's speed, 2 lost their last characters. Enter as text also reaches
    Chrome as an empty edit plus the key, which xterm.js answered with a stray backspace;
  - writes a glide, a paste, a snippet and dictation as a finished composition (`commitWhole`): committed
    outright, Chrome leaves the cursor at the start of xterm.js's textarea, so the next backspace deleted nothing
    and the next word landed in front;
  - deletes with backspace key presses, one per character (backspace, backspace after a glide, word deletes,
    a strip pick replacing a glided word). At first these were text deletions one character at a time, but
    xterm.js notices deleted text only by diffing its textarea on a zero-delay timer, and GitHub's slower
    emulator lost one of two backspaces ("catr" for "car", B18); a key press it acts on at once. The backspace
    swipe shows no highlight there, since it could not be seen;
  - shows no next-word suggestions, which would take the terminal bar's row after every space.
  Suggestions for the word being typed and glide stay. Nothing the keyboard does in an exact field depends on
  reading back what is before the cursor, so text the page keeps differently from what it was sent (xterm.js
  handles key presses itself and leaves its textarea as it was) does no harm.
  Checked in Firefox with real taps: eight typing cases and the bar's Ctrl+B, Esc, Tab and Ctrl+C arrive as
  meant. FieldCompatibilityTest runs xterm.js (bundled in the debug build's assets only) in a WebView for the
  Chromium side: four tests, the first two failing without the rule ("the." and "cat car"). Not compared with
  Gboard: on the AVD it shows only a floating toolbar.
- **Joined-word splits need no seen-pair rule** (6 Oct, the owner's ask to stop nonsense splits such as "nor a"
  from "nora"): requiring the two words to be a pair the word model has seen written, everywhere or only when a
  part has two letters or fewer, was measured on the dev half of JoinedWordsBenchmarkTest (keyboard scoring
  path). It cut words typed on purpose split from 0.8% to 0.7% but joined pairs split right fell from 81.5% to
  76.9% (seen everywhere) or 79.8% (short parts), and splits offered on the strip from 99.4% to 85.6% or 95.1%;
  at equal harm, a higher SPLIT_KEEP with no rule always recovered more. Not shipped; the test half was not
  looked at. The nonsense cuts left are mostly lowercase names the regular words lack, which the names pack
  (on by default) knows, so they are not split there.
- **Word values come from the model** (the owner's design, 6 Oct): "all the baseline rankings from the words
  should come from the initial model ... then the words can move up and down ... the more or less you use
  them", and "when you add a custom dictionary, where would it put the weight". The pack weights (names 0.9,
  development 0.85, computer terms 0.8, imported 0.9) are gone: every word's starting value is the word model's
  count plus its tier's small pseudo-count, whichever list it is in, and personal use moves it up as before.
  Measured on the same data, current weights against none: FUTO swipes top-1 94.4% / 94.4%, TSI typos fixed
  80.6% / 80.6% (made another word 3.3% / 3.3%), technical text pack words glided 89.7% / 89.7% (top-3 96.4% /
  96.7%), every word 94.5% / 94.5%, next word in the three 27.4% / 27.4%. Where words start without a count:
  - an imported list at tier 50, with the rarest regular words (it was 40), unless the file has a frequency
    column ("word,1234" or "word<TAB>1234"): then its commonest quarter, on a log scale of its own counts,
    starts at 35, the next at 40, the rest at 50, never above 35 so a list cannot push the commonest English
    aside. Each word's tier is saved with the list; lists saved before hold bare words and start at 50;
  - the new **Slang and abbreviations** pack (76 words written for this project: lol, lmao, idk, tbh, brb,
    btw, ngl...) at a new floor tier, 70, below every other word, and it ignores any count the model has, so it
    is last until used (the owner asked for it below all the others). Its words are kept as typed, never
    autocorrected (76 of 76), and never corrected to. On by default: with it on or off, FUTO, TSI and technical
    text measure the same to the decimal. Gliding them is weak by design: 15.8% of simulated strokes (20 each)
    read the slang word first, a common word with the same path winning ("been" for "brb"); use lifts them.
    Lowercase "btw" sits in the pack beside the regular "BTW" (the builder claims by spelling), so "btw" typed
    stays lowercase.
  Words moving down, by the word they followed, is the next step (queued).
- **Moving words down where they were turned down: measured, dropped** (6 Oct). The owner's design was built:
  a word turned down after a word (an autocorrect undone, a glide changed, redone or deleted at once, the check
  mark against a correction) cost ln(1 + rejections) more after that word, and a little more everywhere once
  turned down after three or more words; fading over three weeks, capped, taken back by use. No public data
  records people turning suggestions down, so a proxy replayed FUTO's swipes person by person, in each person's
  order, with two simulated keyboards learning the same way (the person writes the word meant after every
  swipe; rebuilt every 10 swipes); where a keyboard misread a swipe, the person turned the wrong word down, and
  only one keyboard kept that. The owner's rule: keep it only if it helps more than it hurts.

  | FUTO swipes (about 28,000, 409-418 people) | Fixed | Broken | Right first try |
  |---|---|---|---|
  | test split, strength 1 (as built) | 0 | 0 | 94.07% / 94.07% |
  | dev split, strength 1 | 0 | 0 | 94.58% / 94.58% |
  | dev split, strength 5 | 0 | 0 | 94.58% / 94.58% |
  | dev split, strength 20 | 0 | 4 | 94.58% / 94.56% |

  There is almost nothing for it to do: in about 28,000 swipes the keyboard misread a swipe as a word the same
  person had already turned down in that spot 5 times. Ordinary learning (the word meant, written after the
  same word) already fixes repeats. Strong enough to act, it hurt: "the", turned down in several places, fell
  everywhere ("of the" read as "of thee", "of three"). Dropped and reverted; the replay test was kept aside,
  not in the tree.
- **Release builds from the tag, checked to reproduce** (R34, 6 Oct). The Release build workflow runs on a
  `v*` tag (ubuntu-24.04, pinned): it builds the unsigned release APKs of both apps from two clean checkouts
  in different directories, fails if they differ, and prints their SHA-256s in the run's summary. The keyboard
  already reproduced. Shebang Voice did not: whisper.cpp's messages name their source files, so the compiler
  wrote the checkout's absolute path into every native library, and the GNU build ID (a hash of the library)
  differed with it. The CMake build now maps the source, build and NDK directories to fixed names
  (`-ffile-prefix-map`), and two builds in different directories give the same bytes. AGP's dependency
  metadata is turned off in both apps (F-Droid asks for it; only AGP's own signing adds it). Releases stay
  signed on the node with `bb sign`, from those same unsigned builds, so a published APK is its tag's build
  plus a signature, which `apksigcopier compare` checks. No build cache and no cached model in the workflow,
  so a run does not depend on an earlier one.
- **Touch logic and the controller's concerns as their own classes** (R26, R27; 6 Oct). What a touch means
  (taps, holds, alternates and backing out of them, swipes from backspace and along the space bar, a glide's
  start and phrase-gliding dips, B16's leaving the row, shift taps and holds, space for a letter above the
  bar) moved from KeyboardView into KeyTouch, plain Kotlin fed touches and timers, so it has unit tests
  (KeyTouchTest, 21); the View only feeds it and draws. Turning B16's row check off fails two of them.
  TextInputController's separable concerns became collaborators it coordinates: EmailOffers, NextWords,
  TextIdentifiers, Corrections, GlideLearning and TargetedWord (showing, dropping, replacing and casing the
  tapped word; what becomes the target stays in the controller). Typing and glide commits stay in the
  controller for now: they share the composing word, the strip and the selection reports, and splitting them
  needs a design of who owns that state. Behaviour is unchanged; all unit tests pass before and after.
- **A quote closes one the paragraph opened** (owner's report, 6 Oct). With pairing on, a quote after a space
  or a full stop always started a pair, so a paragraph that began with a quote got two at its end. A quote is
  now typed alone when the paragraph before the cursor has an odd number of that quote (escaped ones and
  apostrophes after a letter not counted). Counted per paragraph, since an unclosed quote in an earlier one
  (a code comment, a list) says nothing about this one.
- **Saved addresses as cards, only once typed** (owner's ask, 6 Oct). Remembered addresses showed on the
  strip as soon as an email field opened, covering a password manager's card. They are now cards in the
  chip row (the paste chip's style, full text size, scrolling when they do not fit), offered only once
  something is typed, every matching address at once (first.last@example.com and first.last@example.net
  both for "first."), and held back while what is typed could still begin a dictionary word, so "first" gets
  word suggestions and "first." the cards. The chip row now decides a swipe-away when the finger comes down: a
  swipe that scrolls the row to its end stops there, and a new one from the end carries the chips off
  (for the password manager's chips too). Swiped-away cards stay away until the next address in the field.
  Seen on the API 36 emulator: no card on opening, words while the name could still be a word, both cards
  after its full stop, scroll then dismiss, and a tapped card filling in its address.
- **Spaces after punctuation** (owner's asks, 7 Oct). Commas, ! ? ; and : typed straight onto a word owe the
  space after them: it goes in front of the next letter (a glide adds its own), and a space typed instead is
  the only one. A sentence end with its space still owed counts as a sentence start for auto-capitals (B19).
  A full stop typed onto a word decides when the next word ends: the space goes in (with a capital where the
  field starts sentences with one) when the word before is a word the keyboard knows (a word list or the
  personal words; of single letters only "a" and "I") and the two joined are not a known name. Known names
  are word-list entries: dotted names in the development pack (Node.js, Socket.io, package.json),
  abbreviations in the regular words (e.g., a.m., Ph.D.), and web and file endings and lead-ins in the packs
  (.com, .io, .json, .txt, www.), so addresses and filenames stay whole; a run that already has a digit, "/",
  ":", "@" or another full stop never splits. Backspace right after the space goes in takes it back and adds
  the joined name to the personal words, which now accept a full stop inside a word. Considered and not
  done: a space at every full stop (it broke node.js and every filename), and deciding at the letter after
  the full stop (one letter cannot tell "node.js" from a missed space).
- **Opening on letters** (the owner's ask, 14 Oct: a sentence ended with "?" from code mode left the keyboard on
  symbols the next time it came up). The keyboard used to reopen in the mode last used in each app (30 Sep); now
  it opens on letters every time it comes up in a new field, and a field restarted in place keeps its mode. A
  terminal field (no text to read, keys sent as events) still reopens in code mode when that was last used in its
  app, since symbols are most of what is typed there. A field restarted in place as another kind is chosen for
  again (15 Oct, the owner's report: a Firefox form opened on symbols): browsers offer TYPE_NULL while the page
  has no focused input and restart as the form field once it has one, so keeping the mode across that restart
  carried the "terminal" code mode into an ordinary text field.
- **Blocked words** (the owner's ask, 21 Oct: a slur was glided; "there should be no slurs in the dictionary"):
  slurs are never offered, glided, predicted or corrected to. They are taken out of the shipped lists, and
  build_wordlist.py leaves them out of any rebuild. The keyboard also drops them when it loads its words, so a
  learned word or an imported list cannot bring one back. Only Android's personal dictionary, the user's own
  list, still can, as with removed words. Typed letter by letter, one is left as typed. The list
  (assets/dict/blocked.txt, kept with tools/blocked_words.py) holds hashes, so the source does not spell the
  words out. It covers slurs, not profanity. Words that only share letters with one stay ("niggle",
  "raccoon"). Changes to it are not mentioned in the changelog (the owner's ask).
