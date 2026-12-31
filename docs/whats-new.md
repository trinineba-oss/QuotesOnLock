# What's new: Google Play release notes

Paste into Play Console › the release › Release notes (500 characters at most per language).

## This update (since build 399)

<en-US>
• A new lock-screen picture each morning, with the day's line painted in
• Use any quote as your wallpaper, still or moving
• Deep space is now a journey, and Starry Night and the northern lights are redrawn
• Evey: pet her, rub her belly, visit her in Yours
• Haven has a lake that follows the time of day
• Ideas, folktales and how things work in hand-drawn motion
• A comment on thousands of lines, and where to start with every author
• Clearer with large text and screen readers
</en-US>

## In the app

The Play build also shows these notes once on Today, as a "What's new" card, after an update. To add it for a release:

1. Build and push, so CI gives the build its number (the version code).
2. Add a `WhatsNew.Notes(build, lines, help)` entry to `WhatsNew.NOTES` in `WhatsNew.kt`. `lines` are two or three short lines from the notes above (the first is the headline) and `help` names the Help article "Show me" opens.
3. A build with no entry shows no card.
