package com.elt.pprstudio.adc;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.widget.Button;
import android.widget.EditText;
import java.util.EnumMap;
import java.util.Locale;

/** EFDS 1.0.2 lightweight Android mapping. Native theme resources are the color source. */
final class StudioDesign {
    enum Role { CANVAS, SURFACE, CONTAINER, ON_SURFACE, MUTED, OUTLINE, DIVIDER, PRIMARY, ON_PRIMARY, PRIMARY_CONTAINER, ON_PRIMARY_CONTAINER, ERROR, ON_ERROR, ERROR_CONTAINER, ON_ERROR_CONTAINER, SUCCESS, WARNING, INFO, PAPER, PAPER_EDGE, PAPER_INK, PAPER_GUIDE, STAGE }
    enum Action { NEUTRAL, PRIMARY, SELECTED, UNSELECTED, DESTRUCTIVE, TEXT }
    static final int XS = 4, SM = 8, MD = 12, LG = 16, XL = 24, XXL = 32;
    static final int CONTROL = 12, CARD = 16, LARGE = 20, DIALOG = 24, TARGET = 48;
    static final int FAST = 150, STANDARD = 200;
    private final Context context;
    private final EnumMap<Role, Integer> resourceIds = new EnumMap<>(Role.class);

    StudioDesign(Context context) { this.context = context; }

    int color(Role role) {
        Integer id = resourceIds.get(role);
        if (id == null) {
            id = context.getResources().getIdentifier("efds_" + role.name().toLowerCase(Locale.ROOT),
                    "color", context.getPackageName());
            if (id == 0) throw new IllegalStateException("Missing EFDS color: " + role);
            resourceIds.put(role, id);
        }
        return context.getColor(id);
    }

    private int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    GradientDrawable surface(Role fill, int radius, Role border, int stroke) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color(fill));
        shape.setCornerRadius(dp(radius));
        if (border != null) shape.setStroke(dp(stroke), color(border));
        return shape;
    }

    private Drawable stateSurface(Role fill, int radius, Role outline, Role focus) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{-android.R.attr.state_enabled},
                surface(Role.CONTAINER, radius, null, 0));
        states.addState(new int[]{android.R.attr.state_focused}, surface(fill, radius, focus, 2));
        states.addState(new int[]{}, surface(fill, radius, outline, 1));
        return states;
    }

    void button(Button button, Action action) {
        Role fill = switch (action) {
            case PRIMARY -> Role.PRIMARY;
            case SELECTED -> Role.PRIMARY_CONTAINER;
            case DESTRUCTIVE -> Role.ERROR;
            case TEXT -> Role.SURFACE;
            default -> Role.CONTAINER;
        };
        Role ink = switch (action) {
            case PRIMARY -> Role.ON_PRIMARY;
            case SELECTED -> Role.ON_PRIMARY_CONTAINER;
            case DESTRUCTIVE -> Role.ON_ERROR;
            default -> Role.ON_SURFACE;
        };
        Role focus = switch (action) {
            case PRIMARY -> Role.ON_PRIMARY;
            case DESTRUCTIVE -> Role.ON_ERROR;
            default -> Role.PRIMARY;
        };
        int fg = color(ink);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf((fg & 0x00ffffff) | 0x1f000000),
                stateSurface(fill, CONTROL, action == Action.SELECTED ? Role.PRIMARY : null, focus), null));
        button.setTextColor(new ColorStateList(
                new int[][]{new int[]{-android.R.attr.state_enabled}, new int[]{}},
                new int[]{color(Role.MUTED), fg}));
        button.setTypeface(Typeface.create(action == Action.PRIMARY || action == Action.SELECTED ||
                action == Action.DESTRUCTIVE ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        button.setSelected(action == Action.SELECTED);
        button.setTextSize(14);
        button.setMinHeight(dp(TARGET));
        button.setMinWidth(dp(TARGET));
        button.setMinimumWidth(dp(TARGET));
        button.setAllCaps(false);
        button.setPadding(dp(MD), dp(SM), dp(MD), dp(SM));
    }

    void input(EditText field) {
        field.setTextColor(color(Role.ON_SURFACE));
        field.setHintTextColor(color(Role.MUTED));
        field.setBackground(stateSurface(Role.SURFACE, CONTROL, Role.OUTLINE, Role.PRIMARY));
        field.setMinHeight(dp(TARGET));
        field.setPadding(dp(MD), dp(MD), dp(MD), dp(MD));
    }
}
