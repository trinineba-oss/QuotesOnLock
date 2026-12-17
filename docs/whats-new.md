# What's new: Google Play release notes

Paste into Play Console › the release › Release notes (500 characters at most per language).

## This update (the new shape)

<en-US>
• A calmer look: quotes sit on a quiet, softened picture, or a plain page if you prefer
• Today is an endless reader: swipe up for the next quote, as many as you like
• Tap a quote for one page with its context, its author and more like it
• Three places: Today, Library (search, your saved lines and notes, everything to read) and Haven
• A shorter setup: pick a picture and how often, and you're in
• Easier with large text, and lighter on older phones
</en-US>

For the in-app card (`WhatsNew.Notes`), once CI gives the release its build number:

- "A calmer Quotes on Lock"
- "Swipe up on Today for the next quote, for as long as you like."
- "Saved lines and notes now live in Library."
- help: `around`

## In the app

The Play build also shows these notes once on Today, as a "What's new" card, after an update. To add it for a release:

1. Build and push, so CI gives the build its number (the version code).
2. Add a `WhatsNew.Notes(build, lines, help)` entry to `WhatsNew.NOTES` in `WhatsNew.kt`. `lines` are two or three short lines from the notes above (the first is the headline) and `help` names the Help article "Show me" opens.
3. A build with no entry shows no card.
