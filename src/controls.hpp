#pragma once
#include "assets.hpp"
#include "raylib.h"
#include "strings_id.hpp"
#include <algorithm>
#include <cmath>

constexpr float VIRTUAL_W = 960.0f;
constexpr float VIRTUAL_H = 540.0f;

enum class ControlMode { Direct, Virtual, Both };

struct InputEvents {
    bool has_move_to = false;
    Vector2 move_to{0, 0};
    Vector2 move_by{0, 0};
    bool shutter = false;
    bool has_tap = false;
    Vector2 tap_at{0, 0};
    bool toggle_mute = false;
    bool restart_requested = false;
};

struct MobileControls {
    ControlMode mode = ControlMode::Both;
    float btn_scale = 1.0f;
    bool menu_open = false;
    bool editing_layout = false;

    Vector2 joy_pos{130.0f, 415.0f};
    Vector2 shutter_pos{835.0f, 415.0f};
    Vector2 joy_knob{0, 0};

    int dragging_part = 0; // 0=none, 1=joy, 2=shutter
    bool joy_active = false;
    bool prev_down = false;

    static void viewport_transform(float& scale, float& ox, float& oy) {
        float sw = static_cast<float>(GetScreenWidth());
        float sh = static_cast<float>(GetScreenHeight());
        scale = std::min(sw / VIRTUAL_W, sh / VIRTUAL_H);
        ox = (sw - VIRTUAL_W * scale) * 0.5f;
        oy = (sh - VIRTUAL_H * scale) * 0.5f;
    }

    static Vector2 screen_to_virtual(Vector2 s) {
        float scale, ox, oy;
        viewport_transform(scale, ox, oy);
        return Vector2{(s.x - ox) / scale, (s.y - oy) / scale};
    }

    float joy_radius() const { return 58.0f * btn_scale; }
    float shutter_radius() const { return 48.0f * btn_scale; }

    Rectangle menu_rect() const { return Rectangle{VIRTUAL_W - 110.0f, 16.0f, 94.0f, 36.0f}; }

    static bool hit_rect(Vector2 p, Rectangle r) {
        return p.x >= r.x && p.x <= r.x + r.width && p.y >= r.y && p.y <= r.y + r.height;
    }
    static float dist(Vector2 a, Vector2 b) {
        float dx = a.x - b.x, dy = a.y - b.y;
        return std::sqrt(dx * dx + dy * dy);
    }

    InputEvents poll(bool in_world) {
        InputEvents ev;
        float dt = std::min(GetFrameTime(), 0.05f);

        // Keyboard fallback for desktop testing
        if (in_world && !menu_open && !editing_layout) {
            float spd = 340.0f * dt;
            if (IsKeyDown(KEY_A) || IsKeyDown(KEY_LEFT))  ev.move_by.x -= spd;
            if (IsKeyDown(KEY_D) || IsKeyDown(KEY_RIGHT)) ev.move_by.x += spd;
            if (IsKeyDown(KEY_W) || IsKeyDown(KEY_UP))    ev.move_by.y -= spd;
            if (IsKeyDown(KEY_S) || IsKeyDown(KEY_DOWN))  ev.move_by.y += spd;
            if (IsKeyPressed(KEY_SPACE) || IsKeyPressed(KEY_ENTER)) ev.shutter = true;
        }
        if (IsKeyPressed(KEY_M)) ev.toggle_mute = true;
        if (IsKeyPressed(KEY_ESCAPE)) {
            if (editing_layout) editing_layout = false;
            else menu_open = !menu_open;
        }

        int tc = GetTouchPointCount();
        bool down = (tc > 0) || IsMouseButtonDown(MOUSE_LEFT_BUTTON);
        Vector2 ptr_screen = (tc > 0) ? GetTouchPosition(0) : GetMousePosition();
        Vector2 vp = screen_to_virtual(ptr_screen);
        bool just_pressed = down && !prev_down;
        bool just_released = !down && prev_down;

        if (just_pressed) {
            if (hit_rect(vp, menu_rect())) {
                if (editing_layout) editing_layout = false;
                else menu_open = !menu_open;
                prev_down = down;
                return ev;
            }
            if (menu_open) {
                handle_menu_click(vp, ev);
                prev_down = down;
                return ev;
            }
            if (editing_layout) {
                if (dist(vp, joy_pos) <= joy_radius() + 24.0f) dragging_part = 1;
                else if (dist(vp, shutter_pos) <= shutter_radius() + 24.0f) dragging_part = 2;
                prev_down = down;
                return ev;
            }

            if (in_world && (mode == ControlMode::Virtual || mode == ControlMode::Both)) {
                if (dist(vp, shutter_pos) <= shutter_radius() + 14.0f) {
                    ev.shutter = true;
                    prev_down = down;
                    return ev;
                }
                if (dist(vp, joy_pos) <= joy_radius() + 24.0f) {
                    joy_active = true;
                }
            }
            if (!joy_active) {
                ev.has_tap = true;
                ev.tap_at = vp;
                if (in_world && (mode == ControlMode::Direct || mode == ControlMode::Both)) {
                    ev.has_move_to = true;
                    ev.move_to = vp;
                }
            }
        }

        if (down) {
            if (editing_layout) {
                if (dragging_part == 1) {
                    joy_pos.x = std::clamp(vp.x, 70.0f, VIRTUAL_W * 0.55f);
                    joy_pos.y = std::clamp(vp.y, 90.0f, VIRTUAL_H - 70.0f);
                } else if (dragging_part == 2) {
                    shutter_pos.x = std::clamp(vp.x, VIRTUAL_W * 0.45f, VIRTUAL_W - 70.0f);
                    shutter_pos.y = std::clamp(vp.y, 90.0f, VIRTUAL_H - 70.0f);
                }
            } else if (!menu_open && in_world) {
                if (joy_active) {
                    Vector2 d{vp.x - joy_pos.x, vp.y - joy_pos.y};
                    float max_r = joy_radius();
                    float len = std::sqrt(d.x * d.x + d.y * d.y);
                    if (len > max_r) {
                        d.x = d.x / len * max_r;
                        d.y = d.y / len * max_r;
                    }
                    joy_knob = d;
                    ev.move_by.x += (d.x / max_r) * 340.0f * dt;
                    ev.move_by.y += (d.y / max_r) * 340.0f * dt;
                } else if (mode == ControlMode::Direct || mode == ControlMode::Both) {
                    if (!hit_rect(vp, menu_rect()) &&
                        (mode == ControlMode::Direct || dist(vp, shutter_pos) > shutter_radius() + 18.0f)) {
                        ev.has_move_to = true;
                        ev.move_to = vp;
                    }
                }
            }
        }

        if (just_released) {
            if (in_world && !menu_open && !editing_layout && mode == ControlMode::Direct && !hit_rect(vp, menu_rect())) {
                ev.shutter = true;
            }
            joy_active = false;
            joy_knob = {0, 0};
            dragging_part = 0;
        }

        prev_down = down;
        return ev;
    }

    void handle_menu_click(Vector2 p, InputEvents& ev) {
        float px = VIRTUAL_W * 0.5f - 230.0f;
        float py = 68.0f;
        // Mode buttons
        if (hit_rect(p, {px + 24, py + 76, 134, 40}))  mode = ControlMode::Direct;
        if (hit_rect(p, {px + 166, py + 76, 134, 40})) mode = ControlMode::Virtual;
        if (hit_rect(p, {px + 308, py + 76, 128, 40})) mode = ControlMode::Both;
        // Size buttons
        if (hit_rect(p, {px + 24, py + 158, 134, 38}))  btn_scale = 0.8f;
        if (hit_rect(p, {px + 166, py + 158, 134, 38})) btn_scale = 1.0f;
        if (hit_rect(p, {px + 308, py + 158, 128, 38})) btn_scale = 1.25f;
        // Edit layout
        if (hit_rect(p, {px + 24, py + 216, 412, 42})) {
            editing_layout = true;
            menu_open = false;
        }
        // Mute
        if (hit_rect(p, {px + 24, py + 270, 200, 42})) ev.toggle_mute = true;
        // Restart
        if (hit_rect(p, {px + 236, py + 270, 200, 42})) {
            ev.restart_requested = true;
            menu_open = false;
        }
        // Close
        if (hit_rect(p, {px + 130, py + 328, 200, 42})) menu_open = false;
    }

    void draw_btn(const AssetBank& assets, Rectangle r, const char* label, bool active, bool accent = false) const {
        Color bg = accent ? Color{224, 79, 62, 240}
                          : (active ? Color{224, 79, 62, 220} : Color{48, 52, 60, 235});
        DrawRectangleRounded(r, 0.22f, 6, bg);
        DrawRectangleRoundedLines(r, 0.22f, 6, Color{255, 255, 255, static_cast<unsigned char>(active ? 200 : 70)});
        assets.draw_text_centered(label, r.x + r.width * 0.5f, r.y + r.height * 0.5f, 14.0f, WHITE);
    }

    void draw(const AssetBank& assets, bool in_world, bool muted) const {
        // Virtual joystick & shutter
        if (in_world && (mode == ControlMode::Virtual || mode == ControlMode::Both || editing_layout)) {
            float jr = joy_radius();
            float sr = shutter_radius();
            DrawCircleV(joy_pos, jr, Color{24, 26, 32, 130});
            DrawCircleLinesV(joy_pos, jr, editing_layout ? Color{224, 79, 62, 235} : Color{255, 255, 255, 130});
            DrawCircleV(Vector2{joy_pos.x + joy_knob.x, joy_pos.y + joy_knob.y}, jr * 0.44f, Color{240, 240, 240, 210});

            DrawCircleV(shutter_pos, sr, Color{224, 79, 62, 215});
            DrawCircleLinesV(shutter_pos, sr, WHITE);
            assets.draw_text_centered(StringsID::UI_SHUTTER, shutter_pos.x, shutter_pos.y, 16.0f * btn_scale, WHITE);
        }

        if (editing_layout) {
            Rectangle hint{VIRTUAL_W * 0.5f - 245.0f, 20.0f, 490.0f, 36.0f};
            DrawRectangleRounded(hint, 0.35f, 6, Color{24, 26, 32, 230});
            assets.draw_text_centered(StringsID::UI_EDIT_HINT, VIRTUAL_W * 0.5f, 38.0f, 14.0f, WHITE);
        }

        // Top-right MENU / DONE pill
        Rectangle mr = menu_rect();
        DrawRectangleRounded(mr, 0.4f, 6, editing_layout ? Color{224, 79, 62, 240} : Color{24, 26, 32, 210});
        DrawRectangleRoundedLines(mr, 0.4f, 6, Color{255, 255, 255, 120});
        assets.draw_text_centered(editing_layout ? "SELESAI" : StringsID::UI_MENU,
                                  mr.x + mr.width * 0.5f, mr.y + mr.height * 0.5f, 14.0f, WHITE);

        // Modal settings panel
        if (menu_open) {
            DrawRectangle(0, 0, static_cast<int>(VIRTUAL_W), static_cast<int>(VIRTUAL_H), Color{0, 0, 0, 155});
            float px = VIRTUAL_W * 0.5f - 230.0f;
            float py = 68.0f;
            Rectangle panel{px, py, 460.0f, 392.0f};
            DrawRectangleRounded(panel, 0.06f, 8, Color{26, 28, 34, 248});
            DrawRectangleRoundedLines(panel, 0.06f, 8, Color{255, 255, 255, 65});
            assets.draw_text_centered(StringsID::UI_TITLE, VIRTUAL_W * 0.5f, py + 28.0f, 22.0f, WHITE);

            assets.draw_text_centered(StringsID::UI_MODE, px + 95.0f, py + 60.0f, 14.0f, LIGHTGRAY);
            draw_btn(assets, {px + 24, py + 76, 134, 40}, StringsID::UI_DIRECT, mode == ControlMode::Direct);
            draw_btn(assets, {px + 166, py + 76, 134, 40}, StringsID::UI_VIRTUAL, mode == ControlMode::Virtual);
            draw_btn(assets, {px + 308, py + 76, 128, 40}, StringsID::UI_BOTH, mode == ControlMode::Both);

            assets.draw_text_centered(StringsID::UI_SIZE, px + 95.0f, py + 142.0f, 14.0f, LIGHTGRAY);
            draw_btn(assets, {px + 24, py + 158, 134, 38}, StringsID::UI_SMALL, btn_scale < 0.9f);
            draw_btn(assets, {px + 166, py + 158, 134, 38}, StringsID::UI_MEDIUM, btn_scale >= 0.9f && btn_scale <= 1.1f);
            draw_btn(assets, {px + 308, py + 158, 128, 38}, StringsID::UI_LARGE, btn_scale > 1.1f);

            draw_btn(assets, {px + 24, py + 216, 412, 42}, StringsID::UI_EDIT, false);
            draw_btn(assets, {px + 24, py + 270, 200, 42}, muted ? StringsID::UI_MUTE : StringsID::UI_UNMUTE, false);
            draw_btn(assets, {px + 236, py + 270, 200, 42}, StringsID::UI_RESTART, false, true);
            draw_btn(assets, {px + 130, py + 328, 200, 42}, StringsID::UI_CLOSE, false);
        }
    }
};
