use crate::assets::AssetBank;
use crate::strings_id::*;
use macroquad::prelude::*;

pub const VIRTUAL_W: f32 = 960.0;
pub const VIRTUAL_H: f32 = 540.0;

#[derive(Clone, Copy, PartialEq, Eq)]
pub enum ControlMode {
    Direct,
    Virtual,
    Both,
}

pub struct MobileControls {
    pub mode: ControlMode,
    pub button_scale: f32,
    pub joy_norm: Vec2,
    pub shutter_norm: Vec2,
    pub editing_layout: bool,
    pub menu_open: bool,

    joy_touch_id: Option<u64>,
    shutter_touch_id: Option<u64>,
    direct_touch_id: Option<u64>,
    edit_target: u8, // 0=none, 1=joy, 2=shutter

    pub joy_vec: Vec2,
    pub shutter_pressed: bool,
}

impl Default for MobileControls {
    fn default() -> Self {
        Self {
            mode: ControlMode::Both,
            button_scale: 1.0,
            joy_norm: vec2(0.13, 0.75),
            shutter_norm: vec2(0.87, 0.75),
            editing_layout: false,
            menu_open: false,
            joy_touch_id: None,
            shutter_touch_id: None,
            direct_touch_id: None,
            edit_target: 0,
            joy_vec: Vec2::ZERO,
            shutter_pressed: false,
        }
    }
}

pub struct InputEvents {
    pub cam_move_to: Option<Vec2>,
    pub cam_move_by: Vec2,
    pub shutter: bool,
    pub tap_at: Option<Vec2>,
    pub restart_requested: bool,
    pub toggle_mute: bool,
}

impl MobileControls {
    pub fn reset_positions(&mut self) {
        self.joy_norm = vec2(0.13, 0.75);
        self.shutter_norm = vec2(0.87, 0.75);
        self.button_scale = 1.0;
    }

    pub fn viewport_transform() -> (f32, f32, f32) {
        let sw = screen_width().max(1.0);
        let sh = screen_height().max(1.0);
        let scale = (sw / VIRTUAL_W).min(sh / VIRTUAL_H);
        let ox = (sw - VIRTUAL_W * scale) * 0.5;
        let oy = (sh - VIRTUAL_H * scale) * 0.5;
        (scale, ox, oy)
    }

    pub fn to_virtual(pos: Vec2) -> Vec2 {
        let (s, ox, oy) = Self::viewport_transform();
        vec2((pos.x - ox) / s, (pos.y - oy) / s)
    }

    fn joy_radius(&self) -> f32 {
        screen_width().min(screen_height()) * 0.125 * self.button_scale
    }

    fn shutter_radius(&self) -> f32 {
        screen_width().min(screen_height()) * 0.095 * self.button_scale
    }

    fn joy_center(&self) -> Vec2 {
        vec2(screen_width() * self.joy_norm.x, screen_height() * self.joy_norm.y)
    }

    fn shutter_center(&self) -> Vec2 {
        vec2(screen_width() * self.shutter_norm.x, screen_height() * self.shutter_norm.y)
    }

    fn menu_pill_rect() -> Rect {
        let sw = screen_width();
        Rect::new(sw - 96.0, 14.0, 82.0, 38.0)
    }

    pub fn show_virtual(&self, in_world: bool) -> bool {
        in_world && (self.mode == ControlMode::Virtual || self.mode == ControlMode::Both)
    }

    pub fn poll(&mut self, in_world: bool, muted: bool) -> InputEvents {
        let mut ev = InputEvents {
            cam_move_to: None,
            cam_move_by: Vec2::ZERO,
            shutter: false,
            tap_at: None,
            restart_requested: false,
            toggle_mute: false,
        };

        let sw = screen_width().max(1.0);
        let sh = screen_height().max(1.0);

        // Handle Menu modal clicks if open
        if self.menu_open {
            self.poll_menu(&mut ev, muted);
            return ev;
        }

        // Done editing button
        if self.editing_layout {
            let done_rect = Rect::new(sw * 0.5 - 65.0, 16.0, 130.0, 40.0);
            for t in touches() {
                if t.phase == TouchPhase::Started && done_rect.contains(t.position) {
                    self.editing_layout = false;
                    return ev;
                }
                if t.phase == TouchPhase::Started {
                    if t.position.distance(self.joy_center()) <= self.joy_radius() * 1.25 {
                        self.edit_target = 1;
                    } else if t.position.distance(self.shutter_center()) <= self.shutter_radius() * 1.25 {
                        self.edit_target = 2;
                    }
                } else if t.phase == TouchPhase::Moved {
                    if self.edit_target == 1 {
                        self.joy_norm.x = (t.position.x / sw).clamp(0.06, 0.45);
                        self.joy_norm.y = (t.position.y / sh).clamp(0.25, 0.90);
                    } else if self.edit_target == 2 {
                        self.shutter_norm.x = (t.position.x / sw).clamp(0.55, 0.94);
                        self.shutter_norm.y = (t.position.y / sh).clamp(0.25, 0.90);
                    }
                } else if matches!(t.phase, TouchPhase::Ended | TouchPhase::Cancelled) {
                    self.edit_target = 0;
                }
            }
            if is_mouse_button_pressed(MouseButton::Left) {
                let mp: Vec2 = mouse_position().into();
                if done_rect.contains(mp) {
                    self.editing_layout = false;
                    return ev;
                }
                if mp.distance(self.joy_center()) <= self.joy_radius() * 1.25 {
                    self.edit_target = 1;
                } else if mp.distance(self.shutter_center()) <= self.shutter_radius() * 1.25 {
                    self.edit_target = 2;
                }
            }
            if is_mouse_button_down(MouseButton::Left) {
                let mp: Vec2 = mouse_position().into();
                if self.edit_target == 1 {
                    self.joy_norm.x = (mp.x / sw).clamp(0.06, 0.45);
                    self.joy_norm.y = (mp.y / sh).clamp(0.25, 0.90);
                } else if self.edit_target == 2 {
                    self.shutter_norm.x = (mp.x / sw).clamp(0.55, 0.94);
                    self.shutter_norm.y = (mp.y / sh).clamp(0.25, 0.90);
                }
            }
            if is_mouse_button_released(MouseButton::Left) {
                self.edit_target = 0;
            }
            return ev;
        }

        // Top-right MENU pill
        let menu_rect = Self::menu_pill_rect();
        let active_touches = touches();
        let has_touches = !active_touches.is_empty();
        let use_virtual = self.show_virtual(in_world);
        let allow_direct = !in_world || self.mode == ControlMode::Direct || self.mode == ControlMode::Both;

        for t in &active_touches {
            let p = t.position;
            match t.phase {
                TouchPhase::Started => {
                    if menu_rect.contains(p) {
                        self.menu_open = true;
                        self.joy_vec = Vec2::ZERO;
                        self.joy_touch_id = None;
                        self.shutter_touch_id = None;
                        self.direct_touch_id = None;
                        return ev;
                    }
                    if use_virtual && self.joy_touch_id.is_none() && p.distance(self.joy_center()) <= self.joy_radius() * 1.25 {
                        self.joy_touch_id = Some(t.id);
                        self.update_joy(p);
                    } else if use_virtual && self.shutter_touch_id.is_none() && p.distance(self.shutter_center()) <= self.shutter_radius() * 1.25 {
                        self.shutter_touch_id = Some(t.id);
                        self.shutter_pressed = true;
                        ev.shutter = true;
                    } else if allow_direct && self.direct_touch_id.is_none() {
                        self.direct_touch_id = Some(t.id);
                        ev.cam_move_to = Some(Self::to_virtual(p));
                    }
                }
                TouchPhase::Moved | TouchPhase::Stationary => {
                    if self.joy_touch_id == Some(t.id) {
                        self.update_joy(p);
                    } else if self.direct_touch_id == Some(t.id) {
                        ev.cam_move_to = Some(Self::to_virtual(p));
                    }
                }
                TouchPhase::Ended | TouchPhase::Cancelled => {
                    if self.joy_touch_id == Some(t.id) {
                        self.joy_touch_id = None;
                        self.joy_vec = Vec2::ZERO;
                    } else if self.shutter_touch_id == Some(t.id) {
                        self.shutter_touch_id = None;
                        self.shutter_pressed = false;
                    } else if self.direct_touch_id == Some(t.id) {
                        self.direct_touch_id = None;
                        if t.phase == TouchPhase::Ended {
                            let vp = Self::to_virtual(p);
                            ev.cam_move_to = Some(vp);
                            ev.tap_at = Some(vp);
                            if in_world {
                                ev.shutter = true;
                            }
                        }
                    }
                }
            }
        }

        // Desktop mouse fallback when no touches active
        if !has_touches {
            let mp: Vec2 = mouse_position().into();
            if is_mouse_button_pressed(MouseButton::Left) && menu_rect.contains(mp) {
                self.menu_open = true;
                return ev;
            }
            if allow_direct && in_world {
                ev.cam_move_to = Some(Self::to_virtual(mp));
            }
            if is_mouse_button_released(MouseButton::Left) && !menu_rect.contains(mp) {
                let vp = Self::to_virtual(mp);
                ev.tap_at = Some(vp);
                if in_world && allow_direct {
                    ev.shutter = true;
                }
            }
        }

        // Keyboard / D-Pad controls
        let mut kb = self.joy_vec;
        if is_key_down(KeyCode::Left) || is_key_down(KeyCode::A) { kb.x -= 1.0; }
        if is_key_down(KeyCode::Right) || is_key_down(KeyCode::D) { kb.x += 1.0; }
        if is_key_down(KeyCode::Up) || is_key_down(KeyCode::W) { kb.y -= 1.0; }
        if is_key_down(KeyCode::Down) || is_key_down(KeyCode::S) { kb.y += 1.0; }
        if kb.length() > 0.08 {
            ev.cam_move_by = kb.clamp_length_max(1.0) * 7.5;
        }
        if is_key_pressed(KeyCode::Space) || is_key_pressed(KeyCode::Enter) {
            ev.shutter = true;
        }

        ev
    }

    fn update_joy(&mut self, p: Vec2) {
        let r = self.joy_radius().max(1.0);
        let d = (p - self.joy_center()) / r;
        self.joy_vec = if d.length() > 1.0 { d.normalize() } else { d };
    }

    fn menu_panel_rect() -> Rect {
        let w = 420.0_f32.min(screen_width() - 32.0);
        let h = 320.0_f32.min(screen_height() - 32.0);
        Rect::new((screen_width() - w) * 0.5, (screen_height() - h) * 0.5, w, h)
    }

    fn poll_menu(&mut self, ev: &mut InputEvents, _muted: bool) {
        let click_pos = touches()
            .into_iter()
            .find(|t| t.phase == TouchPhase::Ended)
            .map(|t| t.position)
            .or_else(|| {
                if is_mouse_button_released(MouseButton::Left) {
                    Some(mouse_position().into())
                } else {
                    None
                }
            });

        let Some(p) = click_pos else { return; };
        let r = Self::menu_panel_rect();
        let pad = 16.0;
        let bw = (r.w - pad * 2.0 - 12.0) / 3.0;

        // Mode row
        let mode_y = r.y + 72.0;
        for (i, m) in [ControlMode::Direct, ControlMode::Virtual, ControlMode::Both].iter().enumerate() {
            let br = Rect::new(r.x + pad + i as f32 * (bw + 6.0), mode_y, bw, 36.0);
            if br.contains(p) {
                self.mode = *m;
                return;
            }
        }
        // Size row
        let size_y = r.y + 134.0;
        for (i, s) in [0.8_f32, 1.0, 1.25].iter().enumerate() {
            let br = Rect::new(r.x + pad + i as f32 * (bw + 6.0), size_y, bw, 36.0);
            if br.contains(p) {
                self.button_scale = *s;
                return;
            }
        }
        // Action row (Sound, Edit Pos, Reset)
        let act_y = r.y + 190.0;
        if Rect::new(r.x + pad, act_y, bw, 38.0).contains(p) {
            ev.toggle_mute = true;
            return;
        }
        if Rect::new(r.x + pad + bw + 6.0, act_y, bw, 38.0).contains(p) {
            self.menu_open = false;
            self.editing_layout = true;
            return;
        }
        if Rect::new(r.x + pad + (bw + 6.0) * 2.0, act_y, bw, 38.0).contains(p) {
            self.reset_positions();
            return;
        }
        // Bottom row (Restart, Resume)
        let bot_w = (r.w - pad * 2.0 - 8.0) * 0.5;
        let bot_y = r.y + r.h - 54.0;
        if Rect::new(r.x + pad, bot_y, bot_w, 40.0).contains(p) {
            self.menu_open = false;
            ev.restart_requested = true;
            return;
        }
        if Rect::new(r.x + pad + bot_w + 8.0, bot_y, bot_w, 40.0).contains(p) {
            self.menu_open = false;
        }
    }

    pub fn draw(&self, assets: &AssetBank, in_world: bool) {
        let sw = screen_width();
        let accent = Color::from_rgba(224, 79, 62, 255);

        // Virtual Joystick + Shutter
        if self.show_virtual(in_world) || self.editing_layout {
            let jc = self.joy_center();
            let jr = self.joy_radius();
            draw_circle(jc.x, jc.y, jr, Color::from_rgba(22, 22, 22, 110));
            draw_circle_lines(jc.x, jc.y, jr, 2.5, Color::from_rgba(240, 240, 240, 175));
            let knob = jc + self.joy_vec * (jr * 0.52);
            draw_circle(knob.x, knob.y, jr * 0.40, Color::from_rgba(245, 245, 245, 195));

            let sc = self.shutter_center();
            let sr = self.shutter_radius();
            let s_col = if self.shutter_pressed {
                Color::from_rgba(255, 110, 92, 235)
            } else {
                Color::from_rgba(224, 79, 62, 200)
            };
            draw_circle(sc.x, sc.y, sr, s_col);
            draw_circle_lines(sc.x, sc.y, sr, 3.5, Color::from_rgba(255, 255, 255, 225));
            assets.draw_text_centered(SHUTTER_LABEL, sc.x, sc.y, (sr * 0.34).max(12.0), WHITE);
        }

        // Done editing banner
        if self.editing_layout {
            let dr = Rect::new(sw * 0.5 - 65.0, 16.0, 130.0, 40.0);
            draw_rectangle(dr.x, dr.y, dr.w, dr.h, accent);
            assets.draw_text_centered(DONE_EDIT_BTN, dr.x + dr.w * 0.5, dr.y + dr.h * 0.5, 16.0, WHITE);
            return;
        }

        // Floating MENU button
        let mr = Self::menu_pill_rect();
        draw_rectangle(mr.x, mr.y, mr.w, mr.h, Color::from_rgba(28, 28, 28, 190));
        draw_rectangle_lines(mr.x, mr.y, mr.w, mr.h, 1.5, Color::from_rgba(255, 255, 255, 140));
        assets.draw_text_centered(MENU_BUTTON, mr.x + mr.w * 0.5, mr.y + mr.h * 0.5, 15.0, WHITE);

        // Modal pause/settings panel
        if self.menu_open {
            draw_rectangle(0.0, 0.0, screen_width(), screen_height(), Color::from_rgba(0, 0, 0, 160));
            let r = Self::menu_panel_rect();
            draw_rectangle(r.x, r.y, r.w, r.h, Color::from_rgba(24, 24, 24, 245));
            draw_rectangle_lines(r.x, r.y, r.w, r.h, 1.5, Color::from_rgba(255, 255, 255, 70));

            assets.draw_text_centered(PAUSED_TITLE, r.x + r.w * 0.5, r.y + 30.0, 22.0, WHITE);

            let pad = 16.0;
            let bw = (r.w - pad * 2.0 - 12.0) / 3.0;
            let gray = Color::from_rgba(48, 48, 48, 255);

            // Control modes
            assets.draw_text_centered("Mode Kontrol", r.x + r.w * 0.5, r.y + 58.0, 13.0, LIGHTGRAY);
            let labels = ["Sentuh", "Analog", "Keduanya"];
            for (i, m) in [ControlMode::Direct, ControlMode::Virtual, ControlMode::Both].iter().enumerate() {
                let bx = r.x + pad + i as f32 * (bw + 6.0);
                let col = if self.mode == *m { accent } else { gray };
                draw_rectangle(bx, r.y + 72.0, bw, 36.0, col);
                assets.draw_text_centered(labels[i], bx + bw * 0.5, r.y + 90.0, 13.0, WHITE);
            }

            // Button sizes
            assets.draw_text_centered("Ukuran Tombol", r.x + r.w * 0.5, r.y + 120.0, 13.0, LIGHTGRAY);
            let slabels = ["Kecil", "Sedang", "Besar"];
            for (i, s) in [0.8_f32, 1.0, 1.25].iter().enumerate() {
                let bx = r.x + pad + i as f32 * (bw + 6.0);
                let col = if (self.button_scale - *s).abs() < 0.08 { accent } else { gray };
                draw_rectangle(bx, r.y + 134.0, bw, 36.0, col);
                assets.draw_text_centered(slabels[i], bx + bw * 0.5, r.y + 152.0, 13.0, WHITE);
            }

            // Action row
            let sound_lbl = if assets.muted { "Suara: Off" } else { "Suara: On" };
            let alabels = [sound_lbl, EDIT_POS_BTN, RESET_POS_BTN];
            for (i, lbl) in alabels.iter().enumerate() {
                let bx = r.x + pad + i as f32 * (bw + 6.0);
                draw_rectangle(bx, r.y + 190.0, bw, 38.0, gray);
                assets.draw_text_centered(lbl, bx + bw * 0.5, r.y + 209.0, 13.0, WHITE);
            }

            // Bottom buttons
            let bot_w = (r.w - pad * 2.0 - 8.0) * 0.5;
            let bot_y = r.y + r.h - 54.0;
            draw_rectangle(r.x + pad, bot_y, bot_w, 40.0, gray);
            assets.draw_text_centered(RESTART_BTN, r.x + pad + bot_w * 0.5, bot_y + 20.0, 14.0, WHITE);
            draw_rectangle(r.x + pad + bot_w + 8.0, bot_y, bot_w, 40.0, accent);
            assets.draw_text_centered(RESUME_BTN, r.x + pad + bot_w + 8.0 + bot_w * 0.5, bot_y + 20.0, 14.0, WHITE);
        }
    }
}
