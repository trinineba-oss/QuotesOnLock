# Buy me a coffee (approved, to build later)

Approved design: `tip-jar-mockup.png`. Build it once the Google Play payments profile is set up.

- **Where:** one card at the top of Settings › About & backup. Never on Today, the lock screen, widgets or the wallpaper (NoAdsTest keeps it that way).
- **What it is:** a tip jar. Nothing is locked and nothing changes after a tip.
- **Sheet, four one-off tips** (consumable in-app products, so people can tip again):

| Product ID | Name | Line | Price |
|---|---|---|---|
| `tip_coffee` | A coffee | a small thank-you | $2.99 |
| `tip_pie` | Coffee and apple pie | a generous one | $5.99 |
| `tip_gyro` | A gyro | lunch is on you | $8.99 |
| `tip_pizza` | A pizza | dinner for the whole evening | $12.99 |

- **After a tip:** "Thank you", Cicero's "Gratitude is not only the greatest of virtues, but the parent of all the others.", "It means a great deal. Enjoy the quotes.", Close.
- **Play build:** Google Play billing (required for tips to a developer). **GitHub build:** no card, or a link to a Buy Me a Coffee page if one is made later.
- **Also when building:** a short "Tips" paragraph in the privacy policy; the Data safety form gains purchase history.

## Owner steps first

1. Play Console › Settings › Payments profile: legal name, address, bank account, tax form. Check what contact details Play will show publicly once you sell (EU trader rules).
2. Monetize › In-app products: create the four products above as consumables, with the prices you want.
3. Add a licence tester (Settings › License testing) to try a tip without being charged.
