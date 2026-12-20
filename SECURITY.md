# Security

## Reporting a vulnerability

Please report it privately through **Report a vulnerability** on this repository's [Security tab](https://github.com/yonatankarp/re-roll/security), not in a public issue. If the button isn't there, open an issue that asks for a private contact, without the details. Say what is affected, how to reproduce it, and what an attacker gains. You'll get an answer when the report has been read, and a fix lands on `main`, since there are no released versions to backport to yet.

## What counts

The game loads content other people write, so these are the boundaries that matter:

- **Data plugins can't run code.** The game reads plugins only as data (YAML, text, pictures and sounds), refuses symlinks when it scans them, and keeps picture and sound paths inside the plugin folder. Text renders as text, never as HTML.
- **Install from a zip** writes only into the game's content folder, and refuses a zip with a path that climbs out of it.

A way past any of these is a vulnerability. So is a save or a plugin that crashes or hangs the app on load. A cheat that only changes your own single-player game is not.
