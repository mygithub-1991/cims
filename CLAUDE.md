# UI Constitution (Android)

Every new screen or dialog MUST match the existing ones. Reference screens: `FeeListActivity` / `StudentListActivity` (list) and `EnquiryActivity` (programmatic list on `activity_simple_page`). Do not invent a new look.

## Screen skeleton
1. Extend `BaseNavigationActivity` (drawer, toolbar, year chip, favourites star via `favoriteKey`). Call `setupNavigationDrawer(R.id.toolbar, "Title")`.
2. Header: `androidx.appcompat.widget.SearchView` (not iconified, hint "Search by ...", `card_background`, 2dp elevation), then a "Filter by:" row (bold `secondaryTextColor` label + Spinner/CheckBox) on `card_background`, 16dp padding.
3. Rows: `MaterialCardView`, radius `@dimen/card_corner_radius`, elevation `@dimen/card_elevation`, background `card_background`, 12dp bottom margin, tap opens a view/detail screen. Title bold 17sp `secondaryTextColor`; secondary lines 13sp `textColorLight`; problems (overdue, due) in red `#C62828`.
4. Add action: the layout's `FloatingActionButton` tinted `secondaryColor`, white icon.
5. Empty / error text: gray `textColorLight`, 24dp top padding.
6. Dialogs: `AlertDialog`, Cancel + primary action; disable or guard the save so a double tap cannot create two records.

## Rules
- Colours/dimens ONLY from `res/values` (`primaryColor`, `secondaryColor`, `secondaryTextColor`, `textColorLight`, `card_background`, dimens). No hard-coded hex except the shared red above. Must work in light and dark theme.
- Academic year: use `utils/AcademicYear.selected` (defaults to the current year each launch); labels are "YYYY-YYYY".
- Currency "₹" with the existing formatter; dates `dd MMM yyyy`.
- Data goes Room → sync → API like other features, unless explicitly online-only (then comment `shortcut:` and show "No connection - needs internet").
- Add the screen to the drawer menu, manifest (not exported) and Dashboard if it is a main feature.
- Field names, labels and ordering must match the web page of the same feature.
- Before finishing: build, install on the emulator, screenshot the screen next to Fee History and compare.
