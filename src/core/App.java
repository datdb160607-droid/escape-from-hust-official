import java.util.Set;

// Owns the save, sound and window, and moves between screens
final class App {
    static final int LEVEL_1 = 1;
    static final int LEVEL_2 = 2;
    static final int LEVEL_3 = 3;
    static final int FIRST_CLEAR_BONUS = 2;

    final GameAssets assets;
    final GamePanel panel;
    final Save save;
    final Audio audio;
    GameWindow window;
    private CampusArt.Layers campus;
    int shopGuide;

    App(GameAssets assets, GamePanel panel, Save save, Audio audio) {
        this.assets = assets;
        this.panel = panel;
        this.save = save;
        this.audio = audio;
        Fonts.init(assets);
        save.keys.forEach((action, code) -> panel.controls().rebind(action, code));
        Controls.active = panel.controls();
        applySettings();
    }

    Controls controls() {
        return panel.controls();
    }

    static String levelName(int levelId) {
        return switch (levelId) {
            case LEVEL_2 -> "Giải tích 1";
            case LEVEL_3 -> "Vật lý đại cương";
            default -> "Nhập môn Lập trình";
        };
    }

    private CampusArt.Layers campus2;

    private CampusArt.Layers campus3;

    CampusArt.Layers campus3() {
        if (campus3 == null) campus3 = CampusArt.build(Level3.build(), assets);
        return campus3;
    }

    CampusArt.Layers campus2() {
        if (campus2 == null) campus2 = CampusArt.build(Level2.build(), assets);
        return campus2;
    }

    CampusArt.Layers campus() {
        if (campus == null) campus = CampusArt.build(Level1.build(), assets);
        return campus;
    }

    void applySettings() {
        audio.setVolumes(save.musicVolume, save.sfxVolume);
        panel.setPaperFilter(save.paperFilter);
    }

    void saveSettingsAndKeys() {
        save.keys.clear();
        save.keys.putAll(controls().bindings());
        save.write();
        applySettings();
    }

    void sound(Audio.Sfx sfx) {
        audio.play(sfx);
    }

    void go(Screen next) {
        panel.setScreen(next);
        panel.fadeIn();
    }

    void showTitle() {
        audio.music(Audio.Song.MENU);
        go(new TitleScreen(this));
    }

    void showMainMenu() {
        audio.music(Audio.Song.MENU);
        go(new MainMenuScreen(this));
    }

    void play() {
        showLevelSelect();
    }

    private Comics comics;

    Comics comics() {
        if (comics == null) comics = new Comics(assets);
        return comics;
    }

    void showComic(java.util.List<ComicScreen.Page> pages, Runnable then) {
        audio.music(Audio.Song.MENU);
        go(new ComicScreen(this, pages, then));
    }

    private int routeLevel = LEVEL_1;

    void callDad(int fromLevel) {
        routeLevel = fromLevel;
        showComic(comics().callDad(), this::startGoatFight);
    }

    void enterLevel3() {
        showComic(comics().intro3(), this::startLevel3);
    }

    void showGraduation() {
        save.graduated = true;
        save.write();
        go(new GraduationScreen(this, this::showMainMenu));
    }

    void enterLevel2() {
        showComic(comics().intro2(), this::startLevel2);
    }

    void showLevelSelect() {
        audio.music(Audio.Song.MENU);
        go(new LevelSelectScreen(this));
    }

    void showShop(Screen back) {
        go(new ShopScreen(this, back));
    }

    void showSettings(Screen back) {
        go(new SettingsScreen(this, back));
    }

    void showControls(Screen back) {
        go(new ControlsScreen(this, back));
    }

    void showLoadout(Runnable start) {
        go(new LoadoutScreen(this, start));
    }

    void startTutorial(boolean thenLevel) {
        LevelScreen tutorial = new LevelScreen(assets, TutorialLevel.build(), save.loadout, panel::fps);
        tutorial.setHooks(hooksFor(-1, tutorial), Set.of(), controls());
        tutorial.setOnFinish(() -> {
            save.tutorialDone = true;
            save.write();
            if (thenLevel) showLoadout(this::enterLevel1);
            else showLevelSelect();
        });
        go(tutorial);
    }

    void enterLevel1() {
        showComic(comics().intro(), () -> {
            save.introComicSeen = true;
            save.write();
            startLevel1();
        });
    }

    void startLevel1() {
        LevelScreen level = new LevelScreen(assets, Level1.build(), save.loadout, panel::fps);
        level.setEasy(save.easy);
        level.hero().setDevHealth(save.devMode);
        level.setTalent(save.talentOn());
        level.setHooks(hooksFor(LEVEL_1, level), save.coinsTaken(LEVEL_1), controls());
        go(level);
    }

    void startLevel3() {
        LevelScreen level = new LevelScreen(assets, Level3.build(), save.loadout, panel::fps);
        level.setEasy(save.easy);
        level.hero().setDevHealth(save.devMode);
        level.setTalent(save.talentOn());
        level.setHooks(hooksFor(LEVEL_3, level), save.coinsTaken(LEVEL_3), controls());
        go(level);
    }

    // Dev setting: straight to a level's final boss, with the current loadout.
    void startBoss(int levelId) {
        double arena = switch (levelId) {
            case LEVEL_2 -> { startLevel2(); yield Level2.ARENA_LEFT; }
            case LEVEL_3 -> { startLevel3(); yield Level3.ARENA_LEFT; }
            default -> { startLevel1(); yield Level1.ARENA_LEFT; }
        };
        if (panel.screen() instanceof LevelScreen level) level.teleport(arena - 100);
    }

    void startLevel2() {
        LevelScreen level = new LevelScreen(assets, Level2.build(), save.loadout, panel::fps);
        level.setEasy(save.easy);
        level.hero().setDevHealth(save.devMode);
        level.setTalent(save.talentOn());
        level.setHooks(hooksFor(LEVEL_2, level), save.coinsTaken(LEVEL_2), controls());
        go(level);
    }

    private LevelHooks hooksFor(int levelId, LevelScreen screen) {
        return new LevelHooks() {
            @Override public void sound(Audio.Sfx sfx) { audio.play(sfx); }
            @Override public void music(Audio.Song song) { audio.music(song); }
            @Override public void stopMusic() { audio.stopMusic(); }

            @Override
            public void coinTaken(int index) {
                if (levelId > 0) {
                    save.coinsTaken(levelId).add(index);
                    save.write();
                }
            }

            @Override
            public void finished(Result result) {
                if (levelId > 0) showResults(levelId, result);
            }

            @Override
            public void restart() {
                if (levelId == LEVEL_3) startLevel3();
                else if (levelId == LEVEL_2) startLevel2();
                else if (levelId > 0) startLevel1();
                else startTutorial(false);
            }

            @Override
            public void quitToMenu() {
                showLevelSelect();
            }

            @Override
            public boolean callDad() {
                if (levelId <= 0) return false;
                App.this.callDad(levelId);
                return true;
            }

            @Override
            public void farmComic() {
                showComic(comics().farm(), () -> go(screen));
            }
        };
    }

    void startGoatFight() {
        LevelScreen fight = new LevelScreen(assets, GoatRoom.build(), save.loadout, panel::fps);
        fight.setEasy(save.easy);
        fight.hero().setDevHealth(save.devMode);
        fight.setTalent(save.talentOn());
        fight.setHooks(new LevelHooks() {
            @Override public void sound(Audio.Sfx sfx) { audio.play(sfx); }
            @Override public void music(Audio.Song song) { audio.music(song); }
            @Override public void stopMusic() { audio.stopMusic(); }
            @Override public void finished(Result result) { showCeremony(); }
            @Override public void restart() { if (routeLevel == LEVEL_3) startLevel3(); else if (routeLevel == LEVEL_2) startLevel2(); else startLevel1(); }
            @Override public void quitToMenu() { showLevelSelect(); }
        }, Set.of(), controls());
        go(fight);
    }

    void showCeremony() {
        save.hiddenEndingSeen = true;
        save.write();
        go(new CeremonyScreen(this, this::showMainMenu));
    }

    void showResults(int levelId, LevelHooks.Result result) {
        boolean firstClear = !save.levelsCleared.contains(levelId);
        double grade = ResultsScreen.grade(result);
        // Earned passives: note which ones this clear unlocks.
        boolean hocBa = save.unlocked(Passive.HOC_BA), quanHe = save.unlocked(Passive.QUAN_HE), talent = save.talentUnlocked();
        if (!result.easy()) {
            save.clearedNormal.add(levelId);
            if (result.deaths() == 0) save.clearedPerfect.add(levelId);
        }
        String unlockNote = null;
        if (!hocBa && save.unlocked(Passive.HOC_BA)) unlockNote = "Mở khóa nội tại: Học bá!";
        if (!talent && save.talentUnlocked()) unlockNote = unlockNote == null ? "Mở khóa chế độ Lớp tài năng!" : "Mở khóa Học bá và chế độ Lớp tài năng!";
        if (!quanHe && save.unlocked(Passive.QUAN_HE)) unlockNote = "Mở khóa nội tại bí ẩn: ????";
        save.levelsCleared.add(levelId);
        save.bestGrade.merge(levelId, grade, Math::max);
        if (firstClear) {
            save.bonusCoins += FIRST_CLEAR_BONUS;
            save.shopTutorialPending = !save.shopTutorialDone;
        }
        save.write();
        audio.music(Audio.Song.MENU);
        go(new ResultsScreen(this, levelId, result, grade, firstClear, unlockNote));
    }

    void quit() {
        save.write();
        System.exit(0);
    }

    void toggleFullScreen() {
        if (window != null) {
            window.toggleFullScreen();
            save.fullScreen = window.isFullScreen();
            save.write();
        }
    }
}
