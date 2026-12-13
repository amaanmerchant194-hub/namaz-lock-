# Firebase setup for the family leaderboard (free Spark plan)

## What to enable
Only ONE product: **Cloud Firestore**. You do NOT need Authentication, Storage, Realtime Database or Analytics.

## Steps
1. console.firebase.google.com > Add project (turn Google Analytics off).
2. Project overview > Add app > Android icon. Package name: com.namazlock.app (must match exactly). Register app.
3. Download google-services.json and put it in the `app/` folder (next to app/build.gradle.kts).
4. Build > Firestore Database > Create database > choose a location near you > Start in production mode.
5. Firestore > Rules tab > replace everything with the rules below > Publish.
6. Rebuild the app in Android Studio and run it.

## Rules (updated for Namaz Lock 2.0: two new fields, today and missed)
rules_version = '2';
service cloud.firestore {
  match /databases/{db}/documents {
    match /families/{fam}/members/{id} {
      allow read, delete: if true;
      allow create, update: if request.resource.data.keys().hasOnly(['name','points','streak','today','missed','updated'])
        && request.resource.data.name is string && request.resource.data.name.size() <= 20
        && request.resource.data.points is int && request.resource.data.points >= 0 && request.resource.data.points < 1000000
        && request.resource.data.streak is int && request.resource.data.today is int && request.resource.data.missed is int;
    }
  }
}

## How little Firebase is used
- One write only when your numbers changed, at most once every 10 minutes (a prayer award writes straight away).
- One read when you open the Family tab (or tap Refresh). No live listeners.
- The last board is cached on the phone. Login, profile, Quran, bookmarks and points never use Firebase.

## Privacy
Anyone who knows a family code can read the names and points in it. Use a hard-to-guess code and first names only.
