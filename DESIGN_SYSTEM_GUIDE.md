# Design System Quick Reference

## Color Palette

### Primary Colors
```xml
@color/primaryColor        #6366F1  (Indigo)
@color/primaryLightColor   #818CF8  (Light Indigo)
@color/primaryDarkColor    #4F46E5  (Dark Indigo)
```

### Secondary Colors
```xml
@color/secondaryColor      #14B8A6  (Teal)
@color/secondaryLightColor #2DD4BF  (Light Teal)
@color/secondaryDarkColor  #0D9488  (Dark Teal)
```

### Status Colors
```xml
@color/success_green       #10B981
@color/error_red          #EF4444
@color/warning_yellow     #F59E0B
@color/info_blue          #3B82F6
```

### Usage Guidelines
- **Toolbar/Headers**: Use `primaryColor`
- **FAB Buttons**: Use `secondaryColor`
- **Primary Actions**: Use `primaryColor`
- **Destructive Actions**: Use `error_red`
- **Success Messages**: Use `success_green`

## Spacing System

```xml
@dimen/spacing_xs   4dp   (Tiny gaps)
@dimen/spacing_sm   8dp   (Small gaps, list items)
@dimen/spacing_md   16dp  (Standard padding)
@dimen/spacing_lg   24dp  (Section padding)
@dimen/spacing_xl   32dp  (Screen padding)
@dimen/spacing_xxl  48dp  (Major sections)
```

### Usage Examples
```xml
<!-- Card padding -->
android:padding="@dimen/spacing_md"

<!-- List item margin -->
android:layout_margin="@dimen/spacing_sm"

<!-- Screen padding -->
android:padding="@dimen/spacing_lg"
```

## Typography Scale

```xml
@dimen/text_size_caption      12sp  (Captions, labels)
@dimen/text_size_body         14sp  (Body text)
@dimen/text_size_body_large   16sp  (Emphasized body)
@dimen/text_size_title        18sp  (Section titles)
@dimen/text_size_heading      24sp  (Page headings)
@dimen/text_size_display      32sp  (Large displays)
```

### Font Weights
- **Regular**: Default body text
- **Medium**: `android:fontFamily="sans-serif-medium"` for titles
- **Bold**: `android:textStyle="bold"` for emphasis

## Component Specifications

### Cards
```xml
<com.google.android.material.card.MaterialCardView
    app:cardCornerRadius="@dimen/card_corner_radius"  <!-- 16dp -->
    app:cardElevation="@dimen/card_elevation"         <!-- 4dp -->
    app:cardBackgroundColor="@color/card_background"  <!-- white -->
    android:layout_margin="@dimen/spacing_sm" />      <!-- 8dp -->
```

### Buttons
```xml
<Button
    style="@style/Widget.App.Button"
    app:cornerRadius="@dimen/button_corner_radius"    <!-- 12dp -->
    android:minHeight="@dimen/button_height"          <!-- 56dp -->
    app:backgroundTint="@color/primaryColor" />
```

### Text Input Fields
```xml
<com.google.android.material.textfield.TextInputLayout
    style="@style/Widget.App.TextInputLayout"
    android:hint="Label"
    app:startIconDrawable="@drawable/ic_icon"
    app:startIconTint="@color/primaryColor">

    <com.google.android.material.textfield.TextInputEditText
        android:layout_width="match_parent"
        android:layout_height="wrap_content" />
</com.google.android.material.textfield.TextInputLayout>
```

### FAB (Floating Action Button)
```xml
<com.google.android.material.floatingactionbutton.FloatingActionButton
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_gravity="bottom|end"
    android:layout_margin="@dimen/spacing_md"
    android:src="@android:drawable/ic_input_add"
    app:tint="@color/white"
    app:backgroundTint="@color/secondaryColor" />
```

## List Item Pattern

### Custom Card Item
```xml
<com.google.android.material.card.MaterialCardView
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_margin="8dp"
    android:clickable="true"
    android:focusable="true"
    android:foreground="?attr/selectableItemBackground"
    app:cardCornerRadius="@dimen/card_corner_radius"
    app:cardElevation="@dimen/card_elevation">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:padding="@dimen/spacing_md">

        <!-- Icon with circular background -->
        <ImageView
            android:layout_width="48dp"
            android:layout_height="48dp"
            android:background="@drawable/bg_circle_light"
            android:padding="8dp"
            android:src="@android:drawable/ic_icon"
            app:tint="@color/primaryColor" />

        <!-- Content -->
        <LinearLayout
            android:layout_width="0dp"
            android:layout_weight="1"
            android:layout_marginStart="@dimen/spacing_md"
            android:orientation="vertical">

            <TextView
                android:id="@android:id/text1"
                android:textSize="@dimen/text_size_body_large"
                android:textColor="@color/secondaryTextColor"
                android:fontFamily="sans-serif-medium"
                android:textStyle="bold" />

            <TextView
                android:id="@android:id/text2"
                android:layout_marginTop="4dp"
                android:textSize="@dimen/text_size_body"
                android:textColor="@color/textColorLight" />
        </LinearLayout>

        <!-- Arrow indicator -->
        <ImageView
            android:layout_width="24dp"
            android:layout_height="24dp"
            android:layout_gravity="center_vertical"
            android:src="@android:drawable/ic_menu_more"
            app:tint="@color/textColorMuted" />
    </LinearLayout>
</com.google.android.material.card.MaterialCardView>
```

## Activity with Drawer Pattern

```xml
<androidx.drawerlayout.widget.DrawerLayout
    android:id="@+id/drawer_layout"
    android:layout_width="match_parent"
    android:layout_height="match_parent">

    <!-- Main content -->
    <androidx.coordinatorlayout.widget.CoordinatorLayout
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:background="@color/background_gray">

        <!-- AppBar with Toolbar -->
        <com.google.android.material.appbar.AppBarLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:background="@color/primaryColor"
            app:elevation="4dp">

            <com.google.android.material.appbar.MaterialToolbar
                android:id="@+id/toolbar"
                android:layout_width="match_parent"
                android:layout_height="?attr/actionBarSize"
                app:title="Screen Title"
                app:titleTextColor="@color/white"
                app:navigationIconTint="@color/white">

                <ImageButton
                    android:id="@+id/btnLogout"
                    android:layout_width="48dp"
                    android:layout_height="48dp"
                    android:layout_gravity="end"
                    android:layout_marginEnd="8dp"
                    android:background="?attr/selectableItemBackgroundBorderless"
                    android:contentDescription="Logout"
                    android:src="@android:drawable/ic_lock_power_off"
                    app:tint="@color/white" />
            </com.google.android.material.appbar.MaterialToolbar>
        </com.google.android.material.appbar.AppBarLayout>

        <!-- Main content area -->
        <FrameLayout
            android:layout_width="match_parent"
            android:layout_height="match_parent"
            app:layout_behavior="@string/appbar_scrolling_view_behavior">
            <!-- Your content here -->
        </FrameLayout>
    </androidx.coordinatorlayout.widget.CoordinatorLayout>

    <!-- Navigation Drawer -->
    <com.google.android.material.navigation.NavigationView
        android:id="@+id/nav_view"
        android:layout_width="wrap_content"
        android:layout_height="match_parent"
        android:layout_gravity="start"
        android:fitsSystemWindows="true"
        app:headerLayout="@layout/nav_header"
        app:menu="@menu/drawer_menu" />
</androidx.drawerlayout.widget.DrawerLayout>
```

## Kotlin Activity Setup

```kotlin
class YourActivity : BaseNavigationActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_your_with_drawer)

        // Setup navigation drawer
        setupNavigationDrawer(R.id.toolbar, "Screen Title")

        // Your initialization code
    }
}
```

## Common Patterns

### Form Section Card
```xml
<com.google.android.material.card.MaterialCardView
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_margin="@dimen/spacing_sm"
    app:cardCornerRadius="@dimen/card_corner_radius"
    app:cardElevation="@dimen/card_elevation">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        android:padding="@dimen/spacing_md">

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Section Title"
            android:textColor="@color/secondaryTextColor"
            android:textSize="@dimen/text_size_title"
            android:fontFamily="sans-serif-medium"
            android:textStyle="bold" />

        <!-- Form fields here -->

    </LinearLayout>
</com.google.android.material.card.MaterialCardView>
```

### Statistics Card
```xml
<com.google.android.material.card.MaterialCardView
    android:layout_width="0dp"
    android:layout_height="120dp"
    android:layout_columnWeight="1"
    android:layout_margin="@dimen/spacing_sm"
    app:cardCornerRadius="@dimen/card_corner_radius"
    app:cardElevation="@dimen/card_elevation">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:gravity="center"
        android:orientation="vertical"
        android:padding="@dimen/spacing_md">

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Label"
            android:textColor="@color/textColorLight"
            android:textSize="@dimen/text_size_body" />

        <TextView
            android:id="@+id/tvValue"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="@dimen/spacing_sm"
            android:text="0"
            android:textColor="@color/primaryColor"
            android:textSize="32sp"
            android:textStyle="bold" />
    </LinearLayout>
</com.google.android.material.card.MaterialCardView>
```

## Icon Usage

### Icon Colors by Module
- Students: `@color/primaryColor` (Indigo)
- Teachers: `@color/secondaryColor` (Teal)
- Batches: `@color/accentColor` (Amber)
- Attendance: `@color/info_blue` (Blue)
- Fees: `@color/success_green` (Green)
- Reports: `@color/warning_yellow` (Amber)

### Icon Sizes
- Small: 20dp
- Medium: 24dp (standard)
- Large: 32dp
- Featured: 48dp

## Best Practices

### DO ✅
- Use dimension resources for all spacing
- Use color resources for all colors
- Apply consistent corner radius
- Add proper elevation to cards
- Use medium font weight for emphasis
- Include touch feedback (ripple)
- Follow 8dp grid system
- Add content descriptions for accessibility

### DON'T ❌
- Hardcode colors or dimensions
- Mix different corner radius values
- Use inconsistent spacing
- Forget elevation on cards
- Use bold for large text blocks
- Skip accessibility attributes
- Break the grid system
- Use deprecated Material components

## Testing Checklist

When adding new screens:
- [ ] Uses consistent color palette
- [ ] Follows spacing system
- [ ] Has proper corner radius
- [ ] Includes appropriate elevation
- [ ] Typography hierarchy is clear
- [ ] Touch targets are 48dp+
- [ ] Has navigation drawer (if applicable)
- [ ] Matches existing screen patterns
- [ ] Tested on multiple screen sizes
- [ ] Accessibility verified

## Resources Location

```
res/
├── values/
│   ├── colors.xml    (Color palette)
│   ├── themes.xml    (Theme and styles)
│   ├── dimens.xml    (Spacing system)
│   └── strings.xml   (Text content)
├── layout/
│   ├── activity_*.xml      (Screen layouts)
│   ├── item_*.xml          (List items)
│   └── nav_header.xml      (Drawer header)
├── drawable/
│   └── bg_circle_light.xml (Icon background)
└── menu/
    └── drawer_menu.xml     (Navigation menu)
```

## Quick Commands

```bash
# Clean build
./gradlew clean

# Build debug
./gradlew assembleDebug

# Install on device
./gradlew installDebug

# Run lint checks
./gradlew lint

# Generate documentation
./gradlew dokka
```

---

**Last Updated**: March 23, 2026
**Version**: 2.0
**For Questions**: See MODERN_UI_IMPLEMENTATION.md
