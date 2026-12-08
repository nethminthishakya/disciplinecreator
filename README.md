# Discipline Creator

Build discipline one small step at a time: focus timer, gym schedule and alarm, habits, tasks and brain games, with your own garden and town that grow as you work.

**Powered by NTK** · https://disciplinecreator.site

## What is in this folder

| File | What it does |
|---|---|
| `index.html` | The app |
| `admin.html` | Admin page: see every member, their details and progress, and download a CSV |
| `privacy.html` | Privacy notice shown to people when they join |
| `config.js` | Your Firebase web app settings go here |
| `firebase/firestore.rules` | Database rules. Paste them into Firestore → Rules and publish |
| `manifest.webmanifest`, `sw.js`, `icon-*.png` | Let people add the app to their home screen and open it offline |
| `CNAME` | Tells GitHub Pages to use `disciplinecreator.site` |
| `og.jpg` | Picture shown when the link is shared on WhatsApp, Facebook and so on |

## Setup

1. **Firebase project**: at https://console.firebase.google.com create a project.
2. **Sign-in**: Build → Authentication → Get started → Sign-in method → turn on **Email/Password** and **Google**.
   Then Authentication → Settings → Authorized domains → add `disciplinecreator.site` and `www.disciplinecreator.site`.
3. **Database**: Build → Firestore Database → Create database (production mode; pick a location near Sri Lanka, such as `asia-south1` Mumbai).
   Open the **Rules** tab, paste everything from `firebase/firestore.rules`, and press **Publish**.
4. **config.js**: Project settings (gear icon) → General → Your apps → add a **Web** app → copy the `firebaseConfig` values into `config.js`.
5. **GitHub**: put all these files in a repository, then Settings → Pages → Deploy from a branch → `main` / root. Set the custom domain to `disciplinecreator.site`.
6. **Domain**: in Namecheap → Domain List → Manage → Advanced DNS, remove the parking records and add:
   - `A` record, host `@` → `185.199.108.153`
   - `A` record, host `@` → `185.199.109.153`
   - `A` record, host `@` → `185.199.110.153`
   - `A` record, host `@` → `185.199.111.153`
   - `CNAME` record, host `www` → `YOUR-GITHUB-USERNAME.github.io.`
   When GitHub says the DNS check passed, tick **Enforce HTTPS**.
7. **Admin**: join the app yourself. In Firebase → Authentication → Users, copy your **User UID**. In Firestore → Start collection → collection ID `admins` → document ID = your User UID → add a field `role` = `admin` → Save. Then open `https://disciplinecreator.site/admin.html`.

## How data is kept

- `users/{uid}`: each member's profile (name, date of birth, height, weight, email, contact number, photo, how they sign in, when they agreed to the privacy notice).
- `progress/{uid}`: each member's app progress, saved as one block of text about once a minute and whenever the app is closed or hidden.
- `admins/{uid}`: who may open the admin page. Only you can add people here, in the Firebase console.
- The rules let each member read and change only their own documents. Admins can read everyone.
- The app also keeps a copy on the device, so it opens without internet and saves online again when the connection is back.
- Free Firebase use covers 20,000 database writes and 50,000 reads a day. The app writes at most once a minute per member, and only when something changed, so a few hundred active members a day fit in the free plan.
