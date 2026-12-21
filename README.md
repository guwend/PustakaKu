# PustakaKu – Library Management System

An Android app (Java + XML) for managing a campus library. **Members** browse the catalog and request to borrow books. **Admins** manage the inventory, importing book data from the Google Books / Open Library APIs, and approve requests and returns. Data lives in **Firebase Authentication** and **Cloud Firestore**.

> Final project for *Mobile Application Development*, Semester 20261.

---

## Features

| Role | Screens |
|---|---|
| Everyone | Splash (session + role check), Login, Register (always creates a `member`), Profile (change password, logout) |
| Member | Home (greeting, search, categories, recently added), Catalog (2-column grid, search, category filter, **multi-select borrow list**), Book Detail, **Borrow Request form** (one or several books), My Borrowings (status filter, cancel pending, **Chat Admin**), **Private chat with the librarian** (also from Profile) |
| Admin | Dashboard (4 live counters), Book Management (search, stock indicator, edit/delete), Add/Edit Book (**Google Books / Open Library import**), **Bulk Import** (many ISBNs at once), Borrowing Requests (approve/reject), Return Management (process return, overdue warning), **Member Messages** inbox (live unread badge, reply in each member's private room) |

### Course requirements → where they are

| Requirement | Implementation |
|---|---|
| Intent & Activity | 17 Activities. `Book` is passed with `Intent.putExtra` from `CatalogActivity` → `BookDetailActivity` → `BorrowRequestActivity`. The selected books (`ArrayList<Book>`) are passed from `CatalogActivity` → `BorrowRequestActivity`. Search text and category are passed from Home → Catalog. The member's uid and the book title are passed from My Borrowings → `PrivateChatActivity`, and the member's uid/name/ID from `AdminChatListActivity` → `PrivateChatActivity`. Bottom navigation opens Activities with explicit Intents (`util/NavHelper.java`). |
| Text Input | `BorrowRequestActivity`: Member ID and Notes (`TextInputEditText`) |
| Password Input | `BorrowRequestActivity`: password confirmation with visibility toggle. It is verified with Firebase `reauthenticate()`. |
| Spinner | `BorrowRequestActivity`: pickup location. `AddEditBookActivity`: category. |
| CheckBox | `BorrowRequestActivity`: agree to the borrowing rules. `RegisterActivity`: terms. |
| SeekBar | `BorrowRequestActivity`: duration of 1–14 days, which updates the expected return date live. `AddEditBookActivity`: stock of 1–50. |
| Button | `BorrowRequestActivity`: **Submit Request** (`MaterialButton`) |
| Database | Firebase Auth + Cloud Firestore (`users`, `books`, `borrowings`). Approve and return use Firestore **transactions** to keep the stock consistent. A multi-book request is saved with one **WriteBatch** (all or nothing). |
| SharedPreferences | `util/SessionManager.java` caches the logged-in user's name, role and member ID. |

---

## Project structure

```
app/src/main/java/com/example/finalexam2026/
├── model/        User, Book, BorrowRecord, ChatRoom, ChatMessage   (Firestore POJOs)
├── api/          GoogleBooksApi, ApiClient, GoogleBooksResponse   (Retrofit)
├── adapter/      BookAdapter, SelectedBookAdapter, AdminBookAdapter, BorrowingAdapter,
│                 ChatMessageAdapter, ChatRoomAdapter  (RecyclerView)
├── util/         Constants, SessionManager, BorrowCartManager, NavHelper, DateUtils, StatusUtils, ImageUtils, UiUtils
└── ui/
    ├── BaseActivity.java     (edge-to-edge insets, Firebase instances, helpers)
    ├── auth/     SplashActivity, LoginActivity, RegisterActivity
    ├── member/   MemberHomeActivity, CatalogActivity, BookDetailActivity,
    │             BorrowRequestActivity, MyBorrowingsActivity
    ├── common/   ProfileActivity, PrivateChatActivity
    └── admin/    AdminDashboardActivity, BookManagementActivity, AddEditBookActivity,
                  BulkImportActivity, BorrowingManagementActivity, ReturnManagementActivity,
                  AdminChatListActivity
```

Libraries: Material Components 3, RecyclerView, SwipeRefreshLayout, Firebase Auth, Cloud Firestore, Glide (covers), Retrofit + Gson (Google Books, Open Library).

---

## Firebase setup

The project is already linked to a Firebase project through `app/google-services.json`. On a new Firebase project:

1. **Firebase Console → Add project**, then add an Android app with package name `com.example.finalexam2026`.
2. Download `google-services.json` and put it in the `app/` folder.
3. **Authentication → Sign-in method →** enable **Email/Password**.
4. **Firestore Database → Create database** (pick a location and start in *production mode*), then paste the rules below.

### Firestore security rules

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    function signedIn() { return request.auth != null; }
    function isAdmin() {
      return signedIn() &&
        get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'admin';
    }

    match /users/{uid} {
      allow read:   if signedIn() && (request.auth.uid == uid || isAdmin());
      // Self-registration can only create a "member"
      allow create: if signedIn() && request.auth.uid == uid
                    && request.resource.data.role == 'member';
      // A user can't change their own role
      allow update: if isAdmin() || (request.auth.uid == uid
                    && request.resource.data.role == resource.data.role);
      allow delete: if isAdmin();
    }

    match /books/{bookId} {
      allow read:  if signedIn();
      allow write: if isAdmin();
    }

    match /borrowings/{borrowId} {
      allow read:   if signedIn() && (resource.data.userId == request.auth.uid || isAdmin());
      allow create: if signedIn() && request.resource.data.userId == request.auth.uid
                    && request.resource.data.status == 'Pending';
      allow update: if isAdmin();
      // Members may cancel their own pending request
      allow delete: if isAdmin() || (signedIn() && resource.data.userId == request.auth.uid
                    && resource.data.status == 'Pending');
    }

    // Private chat: one room per member, the document ID is the member's uid.
    // A member can only reach chats/{their own uid}; an admin can reach every room.
    match /chats/{memberUid} {
      function ownRoomOrAdmin() {
        return signedIn() && (request.auth.uid == memberUid || isAdmin());
      }
      allow read, create, update: if ownRoomOrAdmin();
      allow delete: if isAdmin();

      match /messages/{messageId} {
        allow read: if ownRoomOrAdmin();
        // The sender must be the signed-in user, with their real role
        allow create: if ownRoomOrAdmin()
                      && request.resource.data.senderUid == request.auth.uid
                      && ((isAdmin() && request.resource.data.senderRole == 'admin')
                          || (!isAdmin() && request.resource.data.senderRole == 'member'));
        allow update: if false;          // messages can't be edited
        allow delete: if isAdmin();
      }
    }
  }
}
```

No composite indexes are needed. Every query uses a single `where` or a single `orderBy`, and the rest is sorted on the device.

> **After adding the chat feature:** open **Firebase Console → Firestore Database → Rules**, replace the rules with the block above (it now includes `match /chats/...`) and click **Publish**. Without it, the chat screens show *Missing or insufficient permissions*.

### Data model

| Collection | Fields |
|---|---|
| `users/{uid}` | `uid`, `name`, `email`, `role` (`member`/`admin`), `memberId` (e.g. `PK2026-48213`), `createdAt` |
| `books/{bookId}` | `bookId`, `isbn`, `title`, `author`, `publisher`, `publishedDate`, `category`, `description`, `coverUrl`, `totalStock`, `availableStock`, `createdAt` |
| `borrowings/{borrowId}` | `borrowId`, `userId`, `userName`, `memberId`, `bookId`, `bookTitle`, `coverUrl`, `pickupLocation`, `notes`, `durationDays`, `borrowDate`, `expectedReturnDate`, `returnDate`, `status` (`Pending`/`Approved`/`Rejected`/`Returned`), `groupId` (same for books requested together), `adminNote` (librarian's note when approving, required reason when rejecting) |
| `chats/{memberUid}` | `memberUid`, `memberName`, `memberId`, `lastMessage`, `lastSenderRole`, `lastTimestamp`, `unreadByAdmin`, `unreadByMember` |
| `chats/{memberUid}/messages/{messageId}` | `messageId`, `senderUid`, `senderRole` (`member`/`admin`), `text`, `timestamp` (server time), `bookRefTitle` (optional) |

Borrowing several books at once: in the **Catalog**, tap the **+** in the corner of a card (or long-press the card) to select it. A bar shows "N books selected" with **Clear** and **Borrow Selected**. The form lists the selected books (each with an **X** to remove it) and creates **one `borrowings` document per book** with the same form data, so admin approval and stock tracking work per book. A member can have at most 3 active (Pending + Approved) borrowings (`Constants.MAX_ACTIVE_BORROWINGS`).

Private chat: every member has **one isolated room** at `chats/{memberUid}` (their Firebase Auth uid is the document ID, so conversations never mix). A member opens it with **Chat Admin** on a borrowing card (the book is shown as *Regarding: …* and attached to the messages) or **Chat with Librarian** in Profile. The admin sees all rooms in **Member Messages**, newest first. Messages arrive in real time (`addSnapshotListener`), are ordered by the server timestamp, and each send updates the room's last message and the other side's unread counter in one `WriteBatch`.

Borrowing flow: **Pending** (the member submits) → **Approved** (the admin approves, `availableStock - 1`) → **Returned** (the admin processes the return, `availableStock + 1`). The admin can also move a Pending request to **Rejected**. Both decisions open a dialog with an **admin note**: optional when approving (e.g. pickup desk/time), required when rejecting (the reason). The member sees it on the borrowing card in **My Borrowings**: an "Admin note" box (light blue when Approved, light gray when Returned) or a light red "Rejection reason" box (Rejected).

---

## Creating an admin account

The app has no "register as admin" option, on purpose. To create an admin:

1. Run the app and **register** a normal account (for example `admin@pustakaku.com`).
2. Open **Firebase Console → Firestore Database → `users`** and find the document whose `email` matches.
3. Change the `role` field from `member` to `admin`.
4. Log out of the app and log in again. You will land on the **Admin Dashboard**.

---

## Running the app

1. Open the project folder in **Android Studio** (a recent version that supports AGP 9.x).
2. Make sure `app/google-services.json` is present.
3. Let Gradle sync, then press **Run ▶** on an emulator or device with **API 24+** and internet access.
4. Suggested demo flow:
   - Log in as the admin → **Add Book** → search an ISBN such as `9780132350884` or a title → **Save to Firestore**. Add a few books.
   - Register a member → open the **Catalog** → open a book → **Borrow Book** → fill in the form → **Submit Request**.
   - Admin → **Requests** → **Approve** (the stock goes down) → **Returns** → **Process Return** (the stock goes back up).
   - Member → **My Borrowings** shows the status badge change.

Build from the command line:

```
./gradlew assembleDebug
```

---

## Book data import: Google Books + Open Library

**Add Book → Import book data** auto-fills the form (title, author, publisher, year, ISBN, cover, synopsis, category) from an ISBN or a title:

1. **Google Books API**: used first, but only when `GOOGLE_BOOKS_API_KEY` is set (see below).
2. **Open Library API** (`openlibrary.org/search.json`): free, **no key and no daily quota**. Used automatically when there is no key, or when Google Books returns an error or finds nothing. The synopsis is loaded from the book's work page (`/works/<id>.json`) and the cover from `covers.openlibrary.org`.

So import works out of the box. The Google Books key is optional.

For an ISBN search, the exact edition (`/isbn/<isbn>.json`) supplies the title, publisher, year and cover, since search results show the work's original title (e.g. *O Alquimista* instead of *The Alchemist*). ISBNs are checked with their check digit before searching.

### Bulk Import (many books at once)

**Dashboard → Bulk Import**, or the icon at the top right of **Book Management**:

1. Paste up to 30 ISBNs, one per line (dashes allowed), or tap **Use sample list** for 11 well-known books.
2. Choose the **copies per book** (SeekBar, 1–20).
3. Tap **Import all**. Each ISBN is looked up on Open Library and saved straight to Firestore, with the category guessed from the book's subjects. A progress bar and a coloured log show the result: ✓ added, • skipped (already in the catalog; ISBN-10 and ISBN-13 forms count as the same book), ✗ failed (wrong check digit, not found, network error).

The category and stock can be changed afterwards with **Edit**.

### Optional: Google Books API key

Google Books requests without a key share one global quota that is almost always used up, so they fail with **HTTP 429**. To use Google Books, each developer needs their own free key:

1. Open [Google Cloud Console](https://console.cloud.google.com/) and select the **same project as Firebase** (`finalexam2026-dc65e`).
2. **APIs & Services → Library →** search for **Books API → Enable**.
3. **APIs & Services → Credentials → Create credentials → API key.** Copy the key. Recommended: **Edit API key → API restrictions → Restrict key → Books API**.
4. Add this line to `local.properties` in the project root. This file is git-ignored, so the key never reaches GitHub:
   ```
   GOOGLE_BOOKS_API_KEY=AIza...your key...
   ```
5. **Sync Gradle** and run the app again. The key reaches the code as `BuildConfig.GOOGLE_BOOKS_API_KEY`.

Without a key, import uses Open Library. If both services are unreachable, admins can still type the book details and paste a cover URL by hand.
