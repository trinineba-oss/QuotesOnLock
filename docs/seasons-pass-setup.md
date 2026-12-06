# Seasons pass: Play Console setup

The app's code for the Seasons pass is in place (`Seasons.kt`, and `src/play/.../SeasonsStores.kt` for Google Play Billing).
It stays hidden until the first seasonal theme is added to `Seasons.themes`, so nobody is offered a pass with nothing in it.
These steps need your Play Console account.

## 1. Payments profile (once)
Play Console › Settings › Payments profile: set up a merchant account if you have not already. Google needs it before any paid product.

## 2. Upload a build that contains the Billing library
Play only lets you create subscriptions after a bundle with the `com.android.vending.BILLING` permission has been uploaded
(to any track, internal testing is enough). Any Play bundle built from this branch onwards has it.

## 3. Create the subscription
Play Console › Monetize with Play › Products › Subscriptions › Create subscription:
- **Product ID:** `seasons_yearly` (must match `Seasons.PRODUCT_ID` exactly; it can never be reused or changed)
- **Name:** Seasons pass
- **Benefits:** New seasonal themes each year · Each credited to the art tradition it is drawn in · Every other theme stays free

Then add a **base plan**:
- **Base plan ID:** `yearly`
- **Type:** Auto-renewing, **billing period 1 year**
- **Price:** the price you chose (Play converts it for other countries; check the local prices it suggests)
- **Grace period / account hold:** leave Play's defaults
- Activate the base plan.

An optional free trial or intro price is an *offer* on the base plan; the app shows the renewing price either way.

## 4. Test it
- Play Console › Settings › License testing: add your Google account. Test purchases are free and renew every few minutes.
- Install the build from the internal testing track (billing does not work on a sideloaded or GitHub build).
- Open Appearance › Theme, tap a seasonal theme, buy the pass, and check that it unlocks; cancel it in Google Play and check that the
  seasonal theme goes back to Starry Night after it ends.

## 5. Data safety form
Policy › App content › Data safety: purchases are handled by Google Play. Declare **Financial info › Purchase history** as
collected only if Play Console asks for it for in-app purchases; the app itself sends nothing to the developer.

## 6. Store listing
Mention the pass under "MADE TO BE YOURS", for example: "Seasons pass (optional, yearly): new themes each season, each drawn in a
craft tradition. Every other theme stays free, and there are never any ads."
