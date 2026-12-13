# What's new: Google Play release notes

Paste into Play Console › the release › Release notes (500 characters at most per language).

## This update (since build 360)

<en-US>
• Haven (once Solace): 20 guided sessions read aloud, new sounds and a Sleep page
• Simple or Everything: start with the essentials, switch any time
• Help you can search, and "What else can it do?"
• Carry on where you left off, and new things to try each day
• New reading: essays, short courses, curiosity trails, dialogues, 40 myths and folktales, 90 great ideas
• Read aloud: choose the voice, its pace and warmth, and listen to essays
• Today's quote on your home-screen wallpaper
</en-US>

## In the app

The Play build also shows these notes once on Today, as a "What's new" card, after an update. To add it for a release:

1. Build and push, so CI gives the build its number (the version code).
2. Add a `WhatsNew.Notes(build, lines, help)` entry to `WhatsNew.NOTES` in `WhatsNew.kt`. `lines` are two or three short lines from the notes above (the first is the headline) and `help` names the Help article "Show me" opens.
3. A build with no entry shows no card.
