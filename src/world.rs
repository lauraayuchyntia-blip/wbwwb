use crate::assets::AssetBank;
use crate::controls::{VIRTUAL_H, VIRTUAL_W};
use crate::strings_id::*;
use macroquad::prelude::*;
use std::f32::consts::{PI, TAU};

pub const CAM_W: f32 = VIRTUAL_W / 4.0;  // 240
pub const CAM_H: f32 = VIRTUAL_H / 4.0;  // 135
pub const TV_X: f32 = VIRTUAL_W * 0.5;
pub const TV_Y: f32 = VIRTUAL_H * 0.5 + 80.0;
pub const TV_OFF_Y: f32 = -113.5;

#[derive(Clone, Copy, PartialEq, Eq)]
pub enum ShapeKind {
    Circle,
    Square,
}

#[derive(Clone, Copy, PartialEq, Eq)]
pub enum PeepClass {
    Normal,
    Hat,
    Lover,
    Crazy,
    Nervous,
    Snobby,
    Angry,
    HappyWeirdo,
    EvilHat,
    Panic,
    Murder,
}

#[derive(Clone, Copy, PartialEq, Eq)]
pub enum Stage {
    Hat,
    Lovers,
    Screamer,
    Nervous,
    Snobby,
    AngryEscalation,
    Evil,
    Panic,
}

#[derive(Clone, Copy, PartialEq, Eq)]
pub enum DirectorPhase {
    Idle,
    Flash,
    MovePhoto,
    CutToTv,
    ZoomOut1,
    SeeViewers,
    ZoomOut2,
}

pub struct AvoidSpot {
    pub x: f32,
    pub y: f32,
    pub r: f32,
}

pub struct Peep {
    pub id: u64,
    pub class: PeepClass,
    pub shape: ShapeKind,
    pub x: f32,
    pub y: f32,
    pub vx: f32,
    pub vy: f32,
    pub speed: f32,
    pub dir: f32,
    pub flip: f32,
    pub hop: f32,
    pub last_hop: f32,
    pub bounce: f32,
    pub bounce_vel: f32,
    pub rotation: f32,
    pub pivot_y: f32,
    pub walking: bool,
    pub loop_bounds: bool,
    pub stunned: bool,
    pub watching: bool,
    pub wearing_hat: bool,
    pub hat_frame: usize,
    pub face_frame: usize,
    pub state_timer: i32,
    pub shocked: bool,
    pub confused: bool,
    pub offended: bool,
    pub embarrassed: bool,
    pub screaming_loops: i32,
    pub shouting: bool,
    pub smug: bool,
    pub red_alpha: f32,
    pub weapon: &'static str,
    pub weapon_frame: usize,
    pub body_frame: usize,
    pub grace: i32,
    pub wander: f32,
    pub mode: i32,
    pub follow_id: Option<u64>,
    pub has_gun_out: bool,
    pub evil_started: bool,
    pub dead: bool,
    pub tick_acc: u32,
}

impl Peep {
    pub fn new(id: u64, class: PeepClass, shape: ShapeKind) -> Self {
        Self {
            id,
            class,
            shape,
            x: rand::gen_range(0.0, VIRTUAL_W),
            y: rand::gen_range(0.0, VIRTUAL_H),
            vx: 0.0,
            vy: 0.0,
            speed: rand::gen_range(1.0, 1.5),
            dir: rand::gen_range(0.0, TAU),
            flip: 1.0,
            hop: rand::gen_range(0.0, 1.0),
            last_hop: 0.0,
            bounce: 1.0,
            bounce_vel: 0.0,
            rotation: 0.0,
            pivot_y: 0.0,
            walking: true,
            loop_bounds: true,
            stunned: false,
            watching: false,
            wearing_hat: false,
            hat_frame: 0,
            face_frame: if class == PeepClass::Lover {
                8
            } else if class == PeepClass::Panic {
                12
            } else {
                0
            },
            state_timer: 0,
            shocked: false,
            confused: false,
            offended: false,
            embarrassed: false,
            screaming_loops: -1,
            shouting: false,
            smug: false,
            red_alpha: 0.0,
            weapon: "gun",
            weapon_frame: 0,
            body_frame: if shape == ShapeKind::Circle { 0 } else { 1 },
            grace: 0,
            wander: 0.0,
            mode: 0,
            follow_id: None,
            has_gun_out: false,
            evil_started: false,
            dead: false,
            tick_acc: 0,
        }
    }

    pub fn draw(&self, assets: &AssetBank) {
        let ds = 0.65;
        let sx = self.bounce * self.flip * ds;
        let sy = (1.0 / self.bounce.max(0.2)) * ds;
        let py = self.y - self.pivot_y;

        match self.class {
            PeepClass::Hat => {
                if let Some(a) = assets.atlases.get("hatguy") {
                    a.draw_frame(0, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
            }
            PeepClass::EvilHat => {
                if let Some(a) = assets.atlases.get("gun") {
                    a.draw_frame(self.weapon_frame, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
                if let Some(a) = assets.atlases.get("hatguy") {
                    a.draw_frame(0, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
            }
            PeepClass::Crazy => {
                if let Some(a) = assets.atlases.get("hangry") {
                    a.draw_frame(self.body_frame, self.x, py, 0.33, 1.0, sx, sy, self.rotation, 1.0);
                }
            }
            PeepClass::HappyWeirdo => {
                if let Some(a) = assets.atlases.get("happy_weirdo") {
                    a.draw_frame(self.body_frame, self.x, py, 0.35, 1.0, sx, sy, self.rotation, 1.0);
                }
            }
            PeepClass::Lover => {
                if let Some(a) = assets.atlases.get("body") {
                    let bf = if self.shape == ShapeKind::Circle { 0 } else { 1 };
                    a.draw_frame(bf, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
                if let Some(a) = assets.atlases.get("face") {
                    a.draw_frame(self.face_frame, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
                if let Some(a) = assets.atlases.get("lover_shirt") {
                    let sf = if self.shape == ShapeKind::Circle { 0 } else { 1 };
                    a.draw_frame(sf, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
                if let Some(a) = assets.atlases.get("lovehat") {
                    a.draw_frame(0, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
            }
            PeepClass::Nervous => {
                if let Some(a) = assets.atlases.get("body") {
                    a.draw_frame(0, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
                if let Some(a) = assets.atlases.get("face_nervous") {
                    a.draw_frame(self.face_frame, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
            }
            PeepClass::Snobby => {
                if let Some(a) = assets.atlases.get("body") {
                    a.draw_frame(1, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
                if let Some(a) = assets.atlases.get("face_snobby") {
                    a.draw_frame(self.face_frame, self.x, py, 0.5, 1.25, sx, sy, self.rotation, 1.0);
                }
                if self.smug {
                    if let Some(a) = assets.atlases.get("face_snobby_hmph") {
                        a.draw_frame((self.tick_acc / 4 % 3 + 1) as usize, self.x, py, 0.5, 1.25, sx, sy, self.rotation, 1.0);
                    }
                }
            }
            PeepClass::Angry => {
                let bf = if self.shape == ShapeKind::Circle { 0 } else { 1 };
                if let Some(a) = assets.atlases.get("body") {
                    a.draw_frame(bf, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
                if let Some(a) = assets.atlases.get("body_red") {
                    a.draw_frame(bf, self.x, py, 0.5, 1.0, sx, sy, self.rotation, self.red_alpha);
                }
                if let Some(a) = assets.atlases.get("face_angry") {
                    a.draw_frame(self.face_frame, self.x, py, 0.333, 1.0, sx, sy, self.rotation, 1.0);
                }
            }
            PeepClass::Murder => {
                let bf = if self.shape == ShapeKind::Circle { 0 } else { 1 };
                if let Some(a) = assets.atlases.get("body") {
                    a.draw_frame(bf, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
                if let Some(a) = assets.atlases.get("face_murder") {
                    a.draw_frame(self.face_frame, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
                let wkey = match self.weapon {
                    "bat" => "weapon_bat",
                    "shotgun" => "weapon_shotgun",
                    "axe" => "weapon_axe",
                    _ => "weapon_gun",
                };
                if let Some(a) = assets.atlases.get(wkey) {
                    a.draw_frame(self.weapon_frame, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
            }
            PeepClass::Normal | PeepClass::Panic => {
                let bf = if self.shape == ShapeKind::Circle { 0 } else { 1 };
                if self.hat_frame > 0 && self.class == PeepClass::Normal {
                    if let Some(a) = assets.atlases.get("hat") {
                        a.draw_frame(self.hat_frame, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                    }
                }
                if let Some(a) = assets.atlases.get("body") {
                    a.draw_frame(bf, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
                if let Some(a) = assets.atlases.get("face") {
                    a.draw_frame(self.face_frame, self.x, py, 0.5, 1.0, sx, sy, self.rotation, 1.0);
                }
            }
        }
    }
}

pub struct Corpse {
    pub x: f32,
    pub y: f32,
    pub z: f32,
    pub vx: f32,
    pub vy: f32,
    pub vz: f32,
    pub frame: usize,
    pub flip: f32,
    pub grounded: bool,
}

pub struct GoreBit {
    pub x: f32,
    pub y: f32,
    pub z: f32,
    pub vx: f32,
    pub vy: f32,
    pub vz: f32,
    pub rot: f32,
    pub vrot: f32,
    pub frame: usize,
    pub grounded: bool,
}

pub struct BloodPool {
    pub x: f32,
    pub y: f32,
    pub scale: f32,
    pub target_scale: f32,
    pub frame: usize,
}

pub struct CricketProp {
    pub x: f32,
    pub y: f32,
    pub z: f32,
    pub flip: f32,
    pub hop_timer: i32,
    pub hop: f32,
}

pub struct GameWorld {
    pub next_id: u64,
    pub peeps: Vec<Peep>,
    pub corpses: Vec<Corpse>,
    pub gore: Vec<GoreBit>,
    pub blood: Vec<BloodPool>,
    pub crickets: Vec<CricketProp>,
    pub avoid_spots: Vec<AvoidSpot>,

    pub stage: Stage,
    pub manifesto_idx: i32,
    pub protest_active: bool,
    pub protest_frame: usize,
    pub protest_stunned: bool,
    pub helping_active: bool,
    pub helping_frame: usize,
    pub helping_done: bool,
    pub helping_timer: i32,

    // Camera
    pub cam_x: f32,
    pub cam_y: f32,
    pub cam_draw_x: f32,
    pub cam_draw_y: f32,
    pub cam_draw_scale: f32,
    pub cam_frozen: bool,
    pub cam_visible: bool,
    pub flash_alpha: f32,
    pub instr_alpha: f32,
    pub instr_dismissed: bool,

    // Director & TV
    pub phase: DirectorPhase,
    pub phase_timer: f32,
    pub chyron_text: String,
    pub chyron_fail: bool,
    pub chyron_nothing: bool,
    pub chyron_alpha: f32,
    pub photo_tex: Option<Texture2D>,
    pub is_watching_tv: bool,
    pub pending_audience: i32,
    pub pending_hat_caught: bool,
    pub pending_lover_caught: bool,
    pub pending_crazy_caught: bool,
    pub pending_nervous_caught: bool,
    pub pending_snobby_caught: bool,
    pub pending_angry_caught: bool,
    pub pending_force_chyron: bool,
    pub pending_cricket: bool,

    // Viewport
    pub view_x: f32,
    pub view_y: f32,
    pub view_scale: f32,
    pub view_start_x: f32,
    pub view_start_y: f32,
    pub view_start_s: f32,

    // Shake & Laptop Zoom Out
    pub shake_intensity: f32,
    pub off_x: f32,
    pub off_y: f32,
    pub snow_alpha: f32,
    pub zoom_started: bool,
    pub zoom_scale: f32,
    pub zoom_timer: f32,
    pub finished_credits: bool,
    pub weapon_idx: usize,
    pub evil_bang_timer: f32,
    pub evil_frozen: bool,
}

impl GameWorld {
    pub fn new() -> Self {
        let mut w = Self {
            next_id: 1,
            peeps: Vec::new(),
            corpses: Vec::new(),
            gore: Vec::new(),
            blood: Vec::new(),
            crickets: Vec::new(),
            avoid_spots: Vec::new(),
            stage: Stage::Hat,
            manifesto_idx: -1,
            protest_active: false,
            protest_frame: 0,
            protest_stunned: false,
            helping_active: false,
            helping_frame: 0,
            helping_done: false,
            helping_timer: 0,
            cam_x: VIRTUAL_W * 0.5,
            cam_y: VIRTUAL_H * 0.5,
            cam_draw_x: VIRTUAL_W * 0.5,
            cam_draw_y: VIRTUAL_H * 0.5,
            cam_draw_scale: 1.0,
            cam_frozen: false,
            cam_visible: true,
            flash_alpha: 0.0,
            instr_alpha: 0.0,
            instr_dismissed: false,
            phase: DirectorPhase::Idle,
            phase_timer: 0.0,
            chyron_text: String::new(),
            chyron_fail: false,
            chyron_nothing: false,
            chyron_alpha: 0.0,
            photo_tex: None,
            is_watching_tv: false,
            pending_audience: 0,
            pending_hat_caught: false,
            pending_lover_caught: false,
            pending_crazy_caught: false,
            pending_nervous_caught: false,
            pending_snobby_caught: false,
            pending_angry_caught: false,
            pending_force_chyron: false,
            pending_cricket: false,
            view_x: VIRTUAL_W * 0.5,
            view_y: VIRTUAL_H * 0.5,
            view_scale: 1.0,
            view_start_x: VIRTUAL_W * 0.5,
            view_start_y: VIRTUAL_H * 0.5,
            view_start_s: 1.0,
            shake_intensity: 0.0,
            off_x: 0.0,
            off_y: 0.0,
            snow_alpha: 0.0,
            zoom_started: false,
            zoom_scale: 1.0,
            zoom_timer: 38.0,
            finished_credits: false,
            weapon_idx: 0,
            evil_bang_timer: 0.0,
            evil_frozen: false,
        };
        w.add_balanced_peeps(20);
        let id = w.alloc_id();
        w.peeps.push(Peep::new(id, PeepClass::Hat, ShapeKind::Circle));
        w
    }

    pub fn alloc_id(&mut self) -> u64 {
        let id = self.next_id;
        self.next_id += 1;
        id
    }

    pub fn add_balanced_peeps(&mut self, count: usize) {
        let mut c = self.peeps.iter().filter(|p| p.class == PeepClass::Normal && p.shape == ShapeKind::Circle).count();
        let mut s = self.peeps.iter().filter(|p| p.class == PeepClass::Normal && p.shape == ShapeKind::Square).count();
        for _ in 0..count {
            let shape = if c < s { c += 1; ShapeKind::Circle } else { s += 1; ShapeKind::Square };
            let id = self.alloc_id();
            self.peeps.push(Peep::new(id, PeepClass::Normal, shape));
        }
    }

    pub fn clamp_camera(&mut self) {
        self.cam_x = self.cam_x.clamp(CAM_W * 0.5, VIRTUAL_W - CAM_W * 0.5);
        self.cam_y = self.cam_y.clamp(CAM_H * 0.5, VIRTUAL_H - CAM_H * 0.5);
    }

    fn in_camera(&self, px: f32, py: f32, pw: f32, ph: f32) -> bool {
        let cl = self.cam_x - CAM_W * 0.5;
        let cr = self.cam_x + CAM_W * 0.5;
        let ct = self.cam_y - CAM_H * 0.5;
        let cb = self.cam_y + CAM_H * 0.5;
        let pl = px - pw * 0.5;
        let pr = px + pw * 0.5;
        let pt = py - ph;
        let pb = py;
        if pr < cl || pl > cr || pb < ct || pt > cb {
            return false;
        }
        let l = cl.max(pl);
        let t = ct.max(pt);
        let r = cr.min(pr);
        let b = cb.min(pb);
        let overlap = (r - l) * (b - t);
        overlap / (pw * ph).max(1.0) > 0.33
    }

    pub fn trigger_shutter(&mut self, assets: &AssetBank, snapshot: Texture2D) {
        if self.cam_frozen || self.phase != DirectorPhase::Idle {
            return;
        }
        self.clamp_camera();
        self.cam_frozen = true;
        self.flash_alpha = 1.0;
        self.instr_dismissed = true;
        self.instr_alpha = 0.0;
        self.photo_tex = Some(snapshot);
        self.phase = DirectorPhase::Flash;
        self.phase_timer = 0.0;

        if self.stage != Stage::Panic {
            assets.play_sfx("cam_snap", 1.0);
        }

        // Evaluate framing & Indonesian chyron headline
        self.pending_audience = 0;
        self.pending_hat_caught = false;
        self.pending_lover_caught = false;
        self.pending_crazy_caught = false;
        self.pending_nervous_caught = false;
        self.pending_snobby_caught = false;
        self.pending_angry_caught = false;
        self.pending_force_chyron = false;
        self.pending_cricket = false;
        self.chyron_nothing = false;

        let mut caught_hat = false;
        let mut caught_normal_hat = false;
        let mut caught_lover = false;
        let mut caught_lover_emb = false;
        let mut caught_crazy = false;
        let mut caught_crazy_screaming = false;
        let mut caught_nervous = false;
        let mut caught_nervous_scared = false;
        let mut caught_snobby = false;
        let mut caught_snobby_smug = false;
        let mut caught_angry = false;
        let mut caught_angry_circle_shout = false;
        let mut caught_angry_square_shout = false;
        let mut caught_shocked = false;
        let mut caught_confused = false;
        let mut caught_evil = false;
        let mut caught_evil_gun = false;
        let mut caught_weirdo = false;
        let mut normal_count = 0usize;

        for p in &self.peeps {
            if p.dead || !self.in_camera(p.x, p.y, 52.0, 78.0) {
                continue;
            }
            match p.class {
                PeepClass::Hat => caught_hat = true,
                PeepClass::Lover => {
                    caught_lover = true;
                    if p.embarrassed { caught_lover_emb = true; }
                }
                PeepClass::Crazy => {
                    caught_crazy = true;
                    if p.screaming_loops >= 0 { caught_crazy_screaming = true; }
                }
                PeepClass::Nervous => {
                    caught_nervous = true;
                    if p.shocked { caught_nervous_scared = true; }
                }
                PeepClass::Snobby => {
                    caught_snobby = true;
                    if p.smug { caught_snobby_smug = true; }
                }
                PeepClass::Angry => {
                    caught_angry = true;
                    if p.shouting {
                        if p.shape == ShapeKind::Circle { caught_angry_circle_shout = true; }
                        else { caught_angry_square_shout = true; }
                    }
                }
                PeepClass::EvilHat => {
                    caught_evil = true;
                    if p.has_gun_out { caught_evil_gun = true; }
                }
                PeepClass::HappyWeirdo => caught_weirdo = true,
                PeepClass::Normal => {
                    normal_count += 1;
                    if p.wearing_hat { caught_normal_hat = true; }
                    if p.shocked { caught_shocked = true; }
                    if p.confused { caught_confused = true; }
                }
                _ => {}
            }
        }
        let cricket_count = self.crickets.iter().filter(|c| self.in_camera(c.x, c.y, 34.0, 34.0)).count();
        let over_tv = (self.cam_x - TV_X).abs() < 70.0 && (self.cam_y - VIRTUAL_H * 0.5).abs() < 45.0;

        self.chyron_text = match self.stage {
            Stage::Hat => {
                if caught_hat {
                    self.pending_hat_caught = true;
                    self.pending_audience = 3;
                    NICE_HAT.to_string()
                } else {
                    self.eval_default_chyron(over_tv, cricket_count, normal_count)
                }
            }
            Stage::Lovers => {
                if caught_lover {
                    if caught_lover_emb { OUTTA_HERE.to_string() }
                    else {
                        self.pending_lover_caught = true;
                        self.pending_force_chyron = true;
                        GET_A_ROOM.to_string()
                    }
                } else if caught_normal_hat {
                    self.pending_audience = 1;
                    NOT_COOL_ANYMORE.to_string()
                } else {
                    self.eval_default_chyron(over_tv, cricket_count, normal_count)
                }
            }
            Stage::Screamer => {
                if caught_crazy {
                    if caught_crazy_screaming {
                        self.pending_crazy_caught = true;
                        self.pending_audience = 2;
                        CRAZY_SQUARE_ATTACKS.to_string()
                    } else if caught_shocked { JUST_MISSED.to_string() }
                    else { SOMETHING_INTERESTING.to_string() }
                } else if caught_shocked {
                    WHO_IS_SCREAMING.to_string()
                } else {
                    self.eval_default_chyron(over_tv, cricket_count, normal_count)
                }
            }
            Stage::Nervous => {
                if caught_nervous {
                    if caught_nervous_scared {
                        if caught_confused {
                            self.pending_nervous_caught = true;
                            self.pending_audience = 2;
                            CIRCLE_FEARS_SQUARES.to_string()
                        } else { WHO_SCARES_THEM.to_string() }
                    } else { SOMETHING_INTERESTING.to_string() }
                } else {
                    self.eval_default_chyron(over_tv, cricket_count, normal_count)
                }
            }
            Stage::Snobby => {
                if caught_snobby {
                    if caught_snobby_smug {
                        self.pending_snobby_caught = true;
                        self.pending_audience = 2;
                        SQUARES_SNUB_CIRCLES.to_string()
                    } else { SOMETHING_INTERESTING.to_string() }
                } else {
                    self.eval_default_chyron(over_tv, cricket_count, normal_count)
                }
            }
            Stage::AngryEscalation => {
                let protest_hit = self.protest_active && self.in_camera(650.0, 200.0, 120.0, 100.0);
                let helping_hit = self.helping_active && self.in_camera(180.0, 170.0, 120.0, 100.0);
                if protest_hit || caught_weirdo || caught_lover || (helping_hit && self.helping_done) {
                    if (self.manifesto_idx as usize) + 1 < MANIFESTO.len() {
                        self.manifesto_idx += 1;
                    }
                    MANIFESTO[self.manifesto_idx.max(0) as usize].to_string()
                } else if helping_hit {
                    NERDS_NOW.to_string()
                } else if caught_angry {
                    if caught_angry_circle_shout || caught_angry_square_shout {
                        self.pending_angry_caught = true;
                        self.pending_audience = 2;
                        let angry_now = self.peeps.iter().filter(|p| p.class == PeepClass::Angry).count();
                        let ratio = (angry_now + 4) as f32 / (self.peeps.len().saturating_sub(1)).max(1) as f32;
                        if ratio >= 1.0 { EVERYONE_HATES.to_string() }
                        else if ratio >= 0.75 { ALMOST_EVERYONE_HATES.to_string() }
                        else if !caught_angry_circle_shout { SQUARES_HATE_CIRCLES.to_string() }
                        else { CIRCLES_HATE_SQUARES.to_string() }
                    } else if caught_shocked { JUST_MISSED.to_string() }
                    else { ARE_THEY_YELLING.to_string() }
                } else if caught_shocked {
                    SHOCKED_PEEP.to_string()
                } else {
                    self.eval_default_chyron(over_tv, cricket_count, normal_count)
                }
            }
            Stage::Evil => {
                if caught_evil_gun { ELLIPSIS.to_string() }
                else if caught_evil { COOL_NO_MORE.to_string() }
                else if caught_angry { SQUARES_HATE_CIRCLES.to_string() }
                else { self.eval_default_chyron(over_tv, cricket_count, normal_count) }
            }
            Stage::Panic => {
                self.pending_force_chyron = true;
                self.pending_audience = 2;
                BE_SCARED.to_string()
            }
        };
    }

    fn eval_default_chyron(&mut self, over_tv: bool, crickets: usize, normals: usize) -> String {
        if over_tv {
            TV_ON_TV.to_string()
        } else if crickets > 0 {
            self.pending_cricket = true;
            if crickets == 1 { CRICKY.to_string() } else { TOO_MANY_CRICKETS.to_string() }
        } else if normals > 0 {
            if normals == 1 { NORMAL_PEEP.to_string() } else { NORMAL_PEEPS.to_string() }
        } else {
            self.chyron_nothing = true;
            WOW_NOTHING.to_string()
        }
    }

    fn apply_cut_consequences(&mut self, assets: &AssetBank) {
        let mut watch_left_c = self.pending_audience;
        let mut watch_left_s = self.pending_audience;
        let mut make_hat = self.pending_hat_caught;

        for p in &mut self.peeps {
            if p.class != PeepClass::Normal { continue; }
            p.watching = false;
            let take_c = p.shape == ShapeKind::Circle && watch_left_c > 0;
            let take_s = p.shape == ShapeKind::Square && watch_left_s > 0;
            if take_c || take_s {
                let offset = if take_c {
                    let i = self.pending_audience - watch_left_c;
                    watch_left_c -= 1;
                    -60.0 - i as f32 * 40.0
                } else {
                    let i = self.pending_audience - watch_left_s;
                    watch_left_s -= 1;
                    60.0 + i as f32 * 40.0
                };
                p.x = TV_X + offset;
                p.y = TV_Y;
                p.walking = false;
                p.watching = true;
                p.face_frame = 1;
                p.flip = if TV_X > p.x { 1.0 } else { -1.0 };
                p.state_timer = 180;
                if make_hat {
                    p.wearing_hat = true;
                    p.hat_frame = 1;
                }
                if self.pending_angry_caught {
                    p.class = PeepClass::Angry;
                    p.face_frame = 5;
                    p.red_alpha = 0.6;
                }
            }
        }
        make_hat = false;
        let _ = make_hat;

        if self.pending_hat_caught {
            self.peeps.retain(|p| p.class != PeepClass::Hat);
            self.add_balanced_peeps(1);
            let id1 = self.alloc_id();
            let id2 = self.alloc_id();
            let mut l1 = Peep::new(id1, PeepClass::Lover, ShapeKind::Circle);
            l1.x = 1000.0; l1.y = 480.0; l1.dir = PI + 0.1; l1.speed = 1.3;
            let mut l2 = Peep::new(id2, PeepClass::Lover, ShapeKind::Square);
            l2.x = 1040.0; l2.y = 485.0; l2.follow_id = Some(id1); l2.speed = 1.3;
            self.peeps.push(l1);
            self.peeps.push(l2);
            self.stage = Stage::Lovers;
        } else if self.stage == Stage::Lovers {
            if self.pending_lover_caught {
                for p in &mut self.peeps {
                    if p.class == PeepClass::Lover {
                        p.embarrassed = true;
                        p.face_frame = 11;
                        p.dir = 0.0;
                        p.speed = 3.0;
                        p.loop_bounds = false;
                    }
                }
            }
            let id = self.alloc_id();
            let mut c = Peep::new(id, PeepClass::Crazy, ShapeKind::Square);
            c.x = 1040.0; c.y = 330.0; c.dir = PI; c.speed = 2.0; c.loop_bounds = false; c.grace = 120;
            self.peeps.push(c);
            self.stage = Stage::Screamer;
        } else if self.pending_crazy_caught {
            self.peeps.retain(|p| p.class != PeepClass::Crazy && p.class != PeepClass::Lover);
            let id = self.alloc_id();
            let mut n = Peep::new(id, PeepClass::Nervous, ShapeKind::Circle);
            n.x = TV_X - 70.0; n.y = TV_Y; n.face_frame = 6;
            self.peeps.push(n);
            self.stage = Stage::Nervous;
        } else if self.pending_nervous_caught {
            self.peeps.retain(|p| p.class != PeepClass::Nervous);
            let id = self.alloc_id();
            let mut s = Peep::new(id, PeepClass::Snobby, ShapeKind::Square);
            s.x = TV_X + 70.0; s.y = TV_Y; s.face_frame = 7;
            self.peeps.push(s);
            self.stage = Stage::Snobby;
        } else if self.pending_snobby_caught {
            self.peeps.retain(|p| p.class != PeepClass::Snobby);
            for p in &mut self.peeps {
                p.wearing_hat = false;
                p.hat_frame = 0;
            }
            let id = self.alloc_id();
            let mut a = Peep::new(id, PeepClass::Angry, ShapeKind::Circle);
            a.x = TV_X - 70.0; a.y = TV_Y; a.face_frame = 10; a.red_alpha = 0.8;
            self.peeps.push(a);
            self.helping_active = true;
            self.stage = Stage::AngryEscalation;
        } else if self.stage == Stage::AngryEscalation {
            let angry_count = self.peeps.iter().filter(|p| p.class == PeepClass::Angry).count();
            let denom = self.peeps.len().saturating_sub(1).max(1);
            if (angry_count as f32 / denom as f32) > 0.5 && !self.protest_active {
                self.protest_active = true;
            }
            if angry_count >= denom {
                let id_h = self.alloc_id();
                let mut h = Peep::new(id_h, PeepClass::HappyWeirdo, ShapeKind::Circle);
                h.x = 540.0; h.y = 470.0; h.walking = false; h.flip = -1.0;
                self.peeps.push(h);
                let id_e = self.alloc_id();
                let mut e = Peep::new(id_e, PeepClass::EvilHat, ShapeKind::Square);
                e.x = -120.0; e.y = 470.0; e.dir = 0.0; e.speed = 1.25; e.loop_bounds = false;
                self.peeps.push(e);
                self.stage = Stage::Evil;
            }
        } else if self.stage == Stage::Panic {
            self.peeps.retain(|p| p.class != PeepClass::EvilHat);
            let had_killers = self.peeps.iter().any(|p| p.class == PeepClass::Murder);
            self.peeps.retain(|p| p.class != PeepClass::Murder);
            if had_killers && !self.zoom_started {
                self.zoom_started = true;
            }
            let weapons = ["gun", "bat", "shotgun", "axe"];
            let id1 = self.alloc_id();
            let mut m1 = Peep::new(id1, PeepClass::Murder, ShapeKind::Circle);
            m1.x = TV_X - 60.0; m1.y = TV_Y; m1.weapon = weapons[self.weapon_idx]; m1.grace = 30;
            let id2 = self.alloc_id();
            let mut m2 = Peep::new(id2, PeepClass::Murder, ShapeKind::Square);
            m2.x = TV_X + 60.0; m2.y = TV_Y; m2.weapon = weapons[(self.weapon_idx + 1) % 4]; m2.grace = 50;
            self.weapon_idx = (self.weapon_idx + 1) % 4;
            self.peeps.push(m1);
            self.peeps.push(m2);
            assets.play_sfx("breaking_news", 0.5);
        }
    }

    pub fn update(&mut self, dt: f32, assets: &AssetBank) {
        if self.flash_alpha > 0.0 {
            self.flash_alpha = (self.flash_alpha - dt * 4.0).max(0.0);
        }
        if !self.instr_dismissed && self.instr_alpha < 1.0 {
            self.instr_alpha = (self.instr_alpha + dt * 1.2).min(1.0);
        }

        // Director state machine
        if self.phase != DirectorPhase::Idle {
            self.phase_timer += dt;
            match self.phase {
                DirectorPhase::Flash => {
                    if self.phase_timer >= 0.25 {
                        self.phase = DirectorPhase::MovePhoto;
                        self.phase_timer = 0.0;
                        if self.stage != Stage::Panic && (self.pending_audience > 0 || self.pending_force_chyron) {
                            assets.play_sfx("breaking_news", 1.0);
                        }
                    }
                }
                DirectorPhase::MovePhoto => {
                    let t = (self.phase_timer / 1.0).clamp(0.0, 1.0);
                    let ease = if t < 0.5 { 2.0 * t * t } else { 1.0 - (-2.0 * t + 2.0).powi(2) * 0.5 };
                    self.cam_draw_x = self.cam_x + (VIRTUAL_W * 0.5 - self.cam_x) * ease;
                    self.cam_draw_y = self.cam_y + (VIRTUAL_H * 0.5 - self.cam_y) * ease;
                    self.cam_draw_scale = 1.0 + (VIRTUAL_W / CAM_W - 1.0) * ease;
                    if t >= 1.0 {
                        self.phase = DirectorPhase::CutToTv;
                        self.phase_timer = 0.0;
                        self.is_watching_tv = true;
                        self.cam_visible = false;
                        self.chyron_alpha = 0.0;
                        self.chyron_fail = !self.pending_force_chyron && self.pending_audience == 0;
                        if self.chyron_fail && self.stage != Stage::Panic {
                            assets.play_sfx("crickets", 1.0);
                            self.crickets.push(CricketProp { x: TV_X + 100.0, y: TV_Y, z: 0.0, flip: -1.0, hop_timer: 260, hop: 0.0 });
                            if self.pending_cricket {
                                self.crickets.push(CricketProp { x: TV_X + 130.0, y: TV_Y, z: 0.0, flip: -1.0, hop_timer: 275, hop: 0.0 });
                            }
                        }
                        self.view_x = TV_X;
                        self.view_y = TV_Y + TV_OFF_Y;
                        self.view_scale = 8.0;
                    }
                }
                DirectorPhase::CutToTv => {
                    self.chyron_alpha = (self.chyron_alpha + dt * 2.0).min(1.0);
                    if self.phase_timer >= 1.5 {
                        self.phase = DirectorPhase::ZoomOut1;
                        self.phase_timer = 0.0;
                        self.view_start_x = self.view_x;
                        self.view_start_y = self.view_y;
                        self.view_start_s = self.view_scale;
                        self.apply_cut_consequences(assets);
                    }
                }
                DirectorPhase::ZoomOut1 => {
                    let t = (self.phase_timer / 1.6).clamp(0.0, 1.0);
                    let e = t * t;
                    self.view_x = self.view_start_x + (TV_X - self.view_start_x) * e;
                    self.view_y = self.view_start_y + (TV_Y + TV_OFF_Y * 0.75 - self.view_start_y) * e;
                    self.view_scale = self.view_start_s + (2.5 - self.view_start_s) * e;
                    if t >= 1.0 {
                        self.phase = DirectorPhase::SeeViewers;
                        self.phase_timer = 0.0;
                    }
                }
                DirectorPhase::SeeViewers => {
                    if self.phase_timer >= 1.6 {
                        self.phase = DirectorPhase::ZoomOut2;
                        self.phase_timer = 0.0;
                        self.is_watching_tv = false;
                        self.view_start_x = self.view_x;
                        self.view_start_y = self.view_y;
                        self.view_start_s = self.view_scale;
                    }
                }
                DirectorPhase::ZoomOut2 => {
                    let t = (self.phase_timer / 1.6).clamp(0.0, 1.0);
                    let e = t * t;
                    self.view_x = self.view_start_x + (VIRTUAL_W * 0.5 - self.view_start_x) * e;
                    self.view_y = self.view_start_y + (VIRTUAL_H * 0.5 - self.view_start_y) * e;
                    self.view_scale = self.view_start_s + (1.0 - self.view_start_s) * e;
                    if t >= 1.0 {
                        self.phase = DirectorPhase::Idle;
                        self.cam_visible = true;
                        self.cam_frozen = false;
                        self.cam_draw_scale = 1.0;
                        self.view_x = VIRTUAL_W * 0.5;
                        self.view_y = VIRTUAL_H * 0.5;
                        self.view_scale = 1.0;
                    }
                }
                DirectorPhase::Idle => {}
            }
        }

        if !self.cam_frozen {
            self.clamp_camera();
            self.cam_draw_x = self.cam_x;
            self.cam_draw_y = self.cam_y;
        }

        // Update peeps
        self.update_peeps(assets);

        // Helping / Protest anims
        if self.helping_active && !self.is_watching_tv {
            self.helping_timer += 1;
            if self.helping_timer % 3 == 0 {
                if self.helping_frame < 110 {
                    self.helping_frame += 1;
                    if self.helping_frame == 12 { assets.play_sfx("scream", 0.9); }
                    if self.helping_frame == 70 {
                        self.helping_done = true;
                        assets.play_sfx("squeak", 1.0);
                    }
                } else {
                    self.helping_frame = 111;
                }
            }
        }
        if self.protest_active {
            if self.protest_stunned {
                self.protest_frame = 31;
            } else if rand::gen_range(0, 3) == 0 {
                self.protest_frame = (self.protest_frame + 1) % 31;
            }
        }

        // Crickets
        for c in &mut self.crickets {
            if c.hop_timer > 0 {
                c.hop_timer -= 1;
            } else {
                c.flip = 1.0;
                c.x += 3.5;
                c.hop += 0.157;
                c.z = -(c.hop.sin().abs()) * 100.0;
            }
        }
        self.crickets.retain(|c| c.x < VIRTUAL_W + 60.0);

        // Corpses, Gore, Blood
        for c in &mut self.corpses {
            if !c.grounded {
                c.x += c.vx; c.y += c.vy; c.z += c.vz; c.vz += 0.7;
                if c.z >= 0.0 {
                    c.z = 0.0; c.grounded = true;
                    self.blood.push(BloodPool { x: c.x, y: c.y, scale: 0.05, target_scale: 0.5, frame: rand::gen_range(0, 3) });
                }
            }
        }
        for g in &mut self.gore {
            if !g.grounded {
                g.x += g.vx; g.y += g.vy; g.z += g.vz; g.vz += 0.8; g.rot += g.vrot;
                if g.z >= 0.0 {
                    g.z = 0.0; g.grounded = true;
                    self.blood.push(BloodPool { x: g.x, y: g.y, scale: 0.05, target_scale: 0.4, frame: rand::gen_range(0, 3) });
                }
            }
        }
        for b in &mut self.blood {
            b.scale = b.scale * 0.85 + b.target_scale * 0.15;
        }

        // Screen shake
        if self.shake_intensity > 0.5 {
            self.off_x = rand::gen_range(-1.0, 1.0) * self.shake_intensity;
            self.off_y = rand::gen_range(-1.0, 1.0) * self.shake_intensity;
            self.shake_intensity *= 0.95;
            self.snow_alpha = (self.snow_alpha * 0.95 + 0.35 * 0.05).min(0.6);
        } else {
            self.off_x = 0.0;
            self.off_y = 0.0;
            self.shake_intensity = 0.0;
        }

        // Zoom out to laptop
        if self.zoom_started && !self.finished_credits {
            self.zoom_scale *= 0.9996;
            self.zoom_timer -= dt;
            if self.zoom_timer <= 0.0 {
                self.finished_credits = true;
            }
        }

        self.peeps.retain(|p| !p.dead);
    }

    fn update_peeps(&mut self, assets: &AssetBank) {
        let len = self.peeps.len();
        let mut kill_targets: Vec<(usize, f32, f32, ShapeKind, &'static str, f32)> = Vec::new();
        let mut trigger_bang = false;

        for i in 0..len {
            self.peeps[i].tick_acc = self.peeps[i].tick_acc.wrapping_add(1);
            let p = &mut self.peeps[i];

            if p.state_timer > 0 {
                p.state_timer -= 1;
                if p.state_timer == 0 && !p.stunned {
                    p.walking = true;
                    p.watching = false;
                    if p.class == PeepClass::Normal { p.face_frame = 0; }
                }
            }

            // Walking velocity
            let (tvx, tvy) = if p.walking {
                (p.dir.cos() * p.speed, p.dir.sin() * p.speed)
            } else {
                (0.0, 0.0)
            };
            p.vx = p.vx * 0.9 + tvx * 0.1;
            p.vy = p.vy * 0.9 + tvy * 0.1;
            p.x += p.vx;
            p.y += p.vy;

            if p.loop_bounds {
                let m = 50.0;
                if p.x < -m { p.x = VIRTUAL_W + m; }
                if p.x > VIRTUAL_W + m { p.x = -m; }
                if p.y < 0.0 { p.y = VIRTUAL_H + m * 2.0; }
                if p.y > VIRTUAL_H + m * 2.0 { p.y = 0.0; }
            }

            // Hop & bounce
            if p.walking {
                p.hop += p.speed / 40.0;
                if p.hop > 1.0 { p.hop -= 1.0; }
                p.flip = if p.vx < 0.0 { -1.0 } else { 1.0 };
                let t = p.hop * TAU;
                p.rotation = t.sin() * 0.1;
                p.pivot_y = t.sin().abs() * 10.0;
                if p.last_hop < 0.5 && p.hop >= 0.5 { p.bounce = 1.2; }
            } else {
                p.rotation = 0.0;
                p.pivot_y = 0.0;
            }
            p.bounce_vel += (1.0 - p.bounce) * 0.2;
            p.bounce += p.bounce_vel;
            p.bounce_vel *= 0.6;
            p.last_hop = p.hop;

            // Hat animation
            if p.class == PeepClass::Normal && p.tick_acc % 3 == 0 {
                if p.wearing_hat && p.hat_frame < 15 {
                    p.hat_frame += 1;
                    if p.hat_frame == 11 {
                        p.bounce = 1.6;
                        assets.play_sfx("squeak", 0.9);
                    }
                    if p.hat_frame == 15 { p.face_frame = 6; }
                }
            }

            // Special peep behaviors
            match p.class {
                PeepClass::Hat | PeepClass::Snobby | PeepClass::Nervous | PeepClass::Angry | PeepClass::HappyWeirdo => {
                    if p.x < 100.0 && p.vx < 0.0 { p.dir += 0.12; }
                    if p.x > 860.0 && p.vx > 0.0 { p.dir += 0.12; }
                    if p.y < 100.0 && p.vy < 0.0 { p.dir += 0.12; }
                    if p.y > 480.0 && p.vy > 0.0 { p.dir += 0.12; }
                    if p.class == PeepClass::Angry {
                        p.red_alpha = (p.red_alpha + 0.01).min(1.0);
                        if p.shouting && p.tick_acc % 3 == 0 {
                            if p.face_frame < 25 { p.face_frame += 1; }
                            else { p.face_frame = 10; p.shouting = false; p.walking = true; }
                        }
                    }
                }
                PeepClass::Crazy => {
                    p.wander = (p.wander + rand::gen_range(-0.01, 0.01)).clamp(-0.05, 0.05);
                    p.dir += p.wander;
                    if p.x < 100.0 && p.vx < 0.0 { p.dir += 0.15; }
                    if p.x > 860.0 && p.vx > 0.0 { p.dir += 0.15; }
                    if p.y < 100.0 && p.vy < 0.0 { p.dir += 0.15; }
                    if p.y > 480.0 && p.vy > 0.0 { p.dir += 0.15; }
                    if p.tick_acc % 2 == 0 {
                        if p.walking {
                            p.body_frame = (p.body_frame + 1) % 10;
                        } else {
                            p.body_frame += 1;
                            if p.screaming_loops > 0 && p.body_frame > 19 {
                                p.body_frame = 16; p.screaming_loops -= 1;
                            } else if p.body_frame > 20 {
                                p.body_frame = 0; p.walking = true; p.screaming_loops -= 1;
                            }
                        }
                    }
                    if p.grace > 0 { p.grace -= 1; }
                    else if p.walking && rand::gen_range(0, 120) == 0 {
                        p.walking = false;
                        p.body_frame = 10;
                        p.screaming_loops = 2;
                        p.grace = 140;
                        assets.play_sfx("scream", 0.9);
                    }
                }
                PeepClass::EvilHat => {
                    if !p.evil_started && p.x > 420.0 {
                        p.evil_started = true;
                        p.walking = false;
                        p.has_gun_out = true;
                        assets.stop_bgm("bg_park");
                        assets.play_sfx("gun_cock", 1.0);
                        self.evil_bang_timer = 4.0;
                    }
                    if p.has_gun_out && p.tick_acc % 3 == 0 && p.weapon_frame < 17 {
                        p.weapon_frame += 1;
                    }
                    if p.evil_started {
                        self.evil_bang_timer -= 1.0 / 60.0;
                        if self.evil_bang_timer <= 0.0 && !self.evil_frozen {
                            self.evil_frozen = true;
                            trigger_bang = true;
                        }
                    }
                }
                PeepClass::Murder => {
                    if p.grace > 0 { p.grace -= 1; }
                    if p.tick_acc % 4 == 0 {
                        p.face_frame = if p.face_frame < 13 { p.face_frame + 1 } else { 9 };
                        if p.weapon_frame < 15 { p.weapon_frame += 1; } else { p.weapon_frame = 5; }
                    }
                }
                _ => {}
            }
        }

        // Pairwise interactions (Nervous, Snobby, Angry, Murder)
        for i in 0..self.peeps.len() {
            let cls = self.peeps[i].class;
            if cls == PeepClass::Murder && self.peeps[i].grace <= 0 {
                let target_shape = if self.peeps[i].shape == ShapeKind::Circle { ShapeKind::Square } else { ShapeKind::Circle };
                let (mx, my, weapon) = (self.peeps[i].x, self.peeps[i].y, self.peeps[i].weapon);
                if let Some(j) = self.peeps.iter().position(|o| !o.dead && o.class == PeepClass::Panic && o.shape == target_shape && (o.x - mx).abs() < 90.0 && (o.y - my).abs() < 55.0) {
                    kill_targets.push((j, self.peeps[j].x, self.peeps[j].y, self.peeps[j].shape, weapon, if mx < self.peeps[j].x { -1.0 } else { 1.0 }));
                    self.peeps[i].grace = 110;
                    self.peeps[i].weapon_frame = 6;
                    assets.play_sfx(if weapon == "shotgun" { "shotgun" } else if weapon == "gun" { "gunshot" } else { "impact" }, 0.35);
                }
            } else if cls == PeepClass::Nervous && !self.peeps[i].shocked {
                let (nx, ny) = (self.peeps[i].x, self.peeps[i].y);
                if let Some(j) = self.peeps.iter().position(|o| o.class == PeepClass::Normal && o.shape == ShapeKind::Square && (o.x - nx).abs() < 80.0 && (o.y - ny).abs() < 45.0) {
                    self.peeps[i].shocked = true;
                    self.peeps[i].face_frame = 19;
                    self.peeps[i].state_timer = 150;
                    self.peeps[j].confused = true;
                    self.peeps[j].face_frame = 4;
                    self.peeps[j].state_timer = 150;
                    assets.play_sfx("peep_gasp", 0.9);
                }
            } else if cls == PeepClass::Snobby && !self.peeps[i].smug {
                let (sx, sy) = (self.peeps[i].x, self.peeps[i].y);
                if let Some(j) = self.peeps.iter().position(|o| o.class == PeepClass::Normal && o.shape == ShapeKind::Circle && (o.x - sx).abs() < 80.0 && (o.y - sy).abs() < 45.0) {
                    self.peeps[i].smug = true;
                    self.peeps[i].face_frame = 18;
                    self.peeps[i].state_timer = 160;
                    self.peeps[j].offended = true;
                    self.peeps[j].face_frame = 5;
                    self.peeps[j].state_timer = 200;
                    assets.play_sfx("peep_hmph", 0.9);
                }
            } else if cls == PeepClass::Angry && self.peeps[i].grace <= 0 {
                let opp = if self.peeps[i].shape == ShapeKind::Circle { ShapeKind::Square } else { ShapeKind::Circle };
                let (ax, ay) = (self.peeps[i].x, self.peeps[i].y);
                if let Some(j) = self.peeps.iter().position(|o| o.shape == opp && o.class == PeepClass::Normal && (o.x - ax).abs() < 85.0 && (o.y - ay).abs() < 45.0) {
                    self.peeps[i].shouting = true;
                    self.peeps[i].walking = false;
                    self.peeps[i].face_frame = 11;
                    self.peeps[i].grace = 150;
                    self.peeps[j].shocked = true;
                    self.peeps[j].face_frame = 3;
                    self.peeps[j].state_timer = 120;
                    assets.play_sfx("shout", 0.45);
                }
            }
        }

        for (j, x, y, shape, weapon, flip) in kill_targets {
            self.peeps[j].dead = true;
            self.shake_intensity = 24.0;
            let f = (if weapon == "shotgun" { 2 } else if weapon == "bat" { 1 } else if weapon == "axe" { 3 } else { 0 } + 2) * 2
                + if shape == ShapeKind::Circle { 0 } else { 1 };
            self.corpses.push(Corpse { x, y, z: -5.0, vx: -flip * 2.5, vy: 0.0, vz: -6.0, frame: f, flip, grounded: false });
            for _ in 0..8 {
                self.gore.push(GoreBit {
                    x, y, z: -12.0,
                    vx: rand::gen_range(-4.0, 4.0),
                    vy: rand::gen_range(-1.5, 1.5),
                    vz: rand::gen_range(-9.0, -4.0),
                    rot: 0.0,
                    vrot: rand::gen_range(-0.3, 0.3),
                    frame: rand::gen_range(0, 3),
                    grounded: false,
                });
            }
            let id = self.alloc_id();
            let mut rep = Peep::new(id, PeepClass::Panic, shape);
            rep.x = if rand::gen_range(0, 2) == 0 { -40.0 } else { VIRTUAL_W + 40.0 };
            rep.y = rand::gen_range(60.0, VIRTUAL_H - 40.0);
            rep.speed = 3.5;
            self.peeps.push(rep);
        }

        if trigger_bang {
            assets.play_sfx("gunshot", 1.0);
            assets.play_bgm("bg_panic", 0.75);
            assets.play_bgm("bg_creepy", 0.75);
            self.shake_intensity = 60.0;
            self.snow_alpha = 0.45;
            self.protest_stunned = true;
            for p in &mut self.peeps {
                if p.class == PeepClass::Normal || p.class == PeepClass::Angry {
                    p.class = PeepClass::Panic;
                    p.face_frame = 12;
                    p.speed = rand::gen_range(3.0, 5.0);
                    p.walking = true;
                } else if p.class == PeepClass::HappyWeirdo {
                    p.dead = true;
                }
            }
            self.stage = Stage::Panic;
        }
    }

    pub fn draw_world(&self, assets: &AssetBank) {
        if let Some(bg) = assets.textures.get("bg") {
            draw_texture(bg, -100.0, -100.0, WHITE);
        }
        for b in &self.blood {
            if let Some(a) = assets.atlases.get("blood") {
                a.draw_frame(b.frame, b.x, b.y, 0.5, 0.5, b.scale, b.scale, 0.0, 1.0);
            }
        }
        if let Some(tv) = assets.textures.get("tv") {
            let tw = tv.width() * 0.5;
            let th = tv.height() * 0.5;
            draw_texture_ex(tv, TV_X - tw * 0.5, TV_Y - th, WHITE, DrawTextureParams { dest_size: Some(vec2(tw, th)), ..Default::default() });
        }
        // TV screen snapshot + Indonesian chyron
        if let Some(tex) = &self.photo_tex {
            let sw = CAM_W * 0.5;
            let sh = CAM_H * 0.5;
            let sx = TV_X - sw * 0.5;
            let sy = TV_Y + TV_OFF_Y - sh * 0.5;
            draw_texture_ex(tex, sx, sy, WHITE, DrawTextureParams { dest_size: Some(vec2(sw, sh)), ..Default::default() });
            if self.chyron_alpha > 0.01 {
                let ckey = if self.chyron_nothing { "chyron3" } else if self.chyron_fail { "chyron2" } else { "chyron" };
                if let Some(ch) = assets.textures.get(ckey) {
                    draw_texture_ex(ch, sx, sy, Color::new(1.0, 1.0, 1.0, self.chyron_alpha), DrawTextureParams { dest_size: Some(vec2(sw, sh)), ..Default::default() });
                }
                let txt = if self.chyron_nothing { CHYRON_NOTHING } else { &self.chyron_text };
                let fsz = if txt.len() > 26 { 7.5 } else { 9.5 };
                assets.draw_text_centered(txt, TV_X, sy + sh * 0.875, fsz, Color::new(1.0, 1.0, 1.0, self.chyron_alpha));
            }
        }
        if self.helping_active {
            if let Some(a) = assets.atlases.get("helping") {
                a.draw_frame(self.helping_frame, 180.0, 170.0, 0.5, 1.0, 0.65, 0.65, 0.0, 1.0);
            }
        }
        if self.protest_active {
            if let Some(a) = assets.atlases.get("peace") {
                a.draw_frame(self.protest_frame, 650.0, 200.0, 0.5, 1.0, 0.65, 0.65, 0.0, 1.0);
            }
        }
        // Depth-sorted peeps
        let mut order: Vec<usize> = (0..self.peeps.len()).collect();
        order.sort_by(|&a, &b| self.peeps[a].y.partial_cmp(&self.peeps[b].y).unwrap_or(std::cmp::Ordering::Equal));
        for idx in order {
            self.peeps[idx].draw(assets);
        }
        for c in &self.corpses {
            if let Some(a) = assets.atlases.get("gore_bodies") {
                a.draw_frame(c.frame, c.x, c.y + c.z, 0.5, 1.0, 0.65 * c.flip, 0.65, 0.0, 1.0);
            }
        }
        for g in &self.gore {
            if let Some(a) = assets.atlases.get("gore") {
                a.draw_frame(g.frame, g.x, g.y + g.z, 0.5, 0.5, 0.5, 0.5, g.rot, 1.0);
            }
        }
        for c in &self.crickets {
            if let Some(a) = assets.atlases.get("cricket") {
                a.draw_frame(0, c.x, c.y + c.z, 0.5, 1.0, 0.25 * c.flip, 0.25, 0.0, 1.0);
            }
        }
    }

    pub fn draw_camera_overlay(&self, assets: &AssetBank) {
        if !self.cam_visible { return; }
        let cw = CAM_W * self.cam_draw_scale;
        let ch = CAM_H * self.cam_draw_scale;
        let lx = self.cam_draw_x - cw * 0.5;
        let ty = self.cam_draw_y - ch * 0.5;

        if self.cam_frozen {
            if let Some(tex) = &self.photo_tex {
                draw_texture_ex(tex, lx, ty, WHITE, DrawTextureParams { dest_size: Some(vec2(cw, ch)), ..Default::default() });
            }
        }
        if self.flash_alpha > 0.01 {
            draw_rectangle(lx, ty, cw, ch, Color::new(1.0, 1.0, 1.0, self.flash_alpha));
        }
        if let Some(frame) = assets.textures.get("cam_frame") {
            let fw = frame.width() * 0.5 * self.cam_draw_scale;
            let fh = frame.height() * 0.5 * self.cam_draw_scale;
            draw_texture_ex(frame, self.cam_draw_x - fw * 0.5, self.cam_draw_y - fh * 0.5, WHITE, DrawTextureParams { dest_size: Some(vec2(fw, fh)), ..Default::default() });
        }
        if self.instr_alpha > 0.01 {
            let bg = Color::new(0.06, 0.06, 0.06, self.instr_alpha * 0.8);
            draw_rectangle(self.cam_draw_x - 90.0, self.cam_draw_y + 70.0, 180.0, 28.0, bg);
            assets.draw_text_centered(POINT_AND_CLICK, self.cam_draw_x, self.cam_draw_y + 84.0, 14.0, Color::new(1.0, 1.0, 1.0, self.instr_alpha));
        }
    }
}
