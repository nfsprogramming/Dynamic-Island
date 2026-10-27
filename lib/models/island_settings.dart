import 'package:shared_preferences/shared_preferences.dart';

enum CutoutAlignment {
  center,
  left,
  right,
}

class IslandSettings {
  double compactWidth;
  double compactHeight;
  double expandedWidth;
  double expandedHeight;
  double topMargin;
  double cornerRadius;
  CutoutAlignment cutoutAlignment;
  bool hideWhenIdle;
  double idleWidth;
  double idleHeight;
  bool showOnLockscreen;

  IslandSettings({
    this.compactWidth = 210.0,
    this.compactHeight = 46.0,
    this.expandedWidth = 355.0,
    this.expandedHeight = 160.0,
    this.topMargin = 12.0,
    this.cornerRadius = 23.0,
    this.cutoutAlignment = CutoutAlignment.center,
    this.hideWhenIdle = false,
    this.idleWidth = 110.0,
    this.idleHeight = 32.0,
    this.showOnLockscreen = true,
  });

  Map<String, dynamic> toMap() {
    sanitize();
    return {
      'compactWidth': compactWidth,
      'compactHeight': compactHeight,
      'expandedWidth': expandedWidth,
      'expandedHeight': expandedHeight,
      'topMargin': topMargin,
      'cornerRadius': cornerRadius,
      'cutoutAlignment': cutoutAlignment.name,
      'hideWhenIdle': hideWhenIdle,
      'idleWidth': idleWidth,
      'idleHeight': idleHeight,
      'showOnLockscreen': showOnLockscreen,
    };
  }

  Future<void> save() async {
    sanitize();
    final prefs = await SharedPreferences.getInstance();
    await prefs.setDouble('compactWidth', compactWidth);
    await prefs.setDouble('compactHeight', compactHeight);
    await prefs.setDouble('expandedWidth', expandedWidth);
    await prefs.setDouble('expandedHeight', expandedHeight);
    await prefs.setDouble('topMargin', topMargin);
    await prefs.setDouble('cornerRadius', cornerRadius);
    await prefs.setString('cutoutAlignment', cutoutAlignment.name);
    await prefs.setBool('hideWhenIdle', hideWhenIdle);
    await prefs.setDouble('idleWidth', idleWidth);
    await prefs.setDouble('idleHeight', idleHeight);
    await prefs.setBool('showOnLockscreen', showOnLockscreen);
  }

  static Future<IslandSettings> load() async {
    final prefs = await SharedPreferences.getInstance();
    final settings = IslandSettings(
      compactWidth: prefs.getDouble('compactWidth') ?? 210.0,
      compactHeight: prefs.getDouble('compactHeight') ?? 46.0,
      expandedWidth: prefs.getDouble('expandedWidth') ?? 355.0,
      expandedHeight: prefs.getDouble('expandedHeight') ?? 160.0,
      topMargin: prefs.getDouble('topMargin') ?? 12.0,
      cornerRadius: prefs.getDouble('cornerRadius') ?? 23.0,
      cutoutAlignment: CutoutAlignment.values.firstWhere(
        (e) => e.name == (prefs.getString('cutoutAlignment') ?? 'center'),
        orElse: () => CutoutAlignment.center,
      ),
      hideWhenIdle: prefs.getBool('hideWhenIdle') ?? false,
      idleWidth: prefs.getDouble('idleWidth') ?? 110.0,
      idleHeight: prefs.getDouble('idleHeight') ?? 32.0,
      showOnLockscreen: prefs.getBool('showOnLockscreen') ?? true,
    );
    settings.sanitize();
    return settings;
  }

  /// Clamps every persisted/edited value into the same ranges the settings UI
  /// enforces. Values restored from SharedPreferences (or any other source)
  /// can otherwise contain NaN or out-of-range numbers that would be pushed
  /// straight into native WindowManager layout calls.
  void sanitize() {
    double clean(double v, double fallback, double min, double max) {
      if (v.isNaN || v.isInfinite) return fallback;
      return v.clamp(min, max).toDouble();
    }

    compactWidth = clean(compactWidth, 210.0, 60.0, 420.0);
    compactHeight = clean(compactHeight, 46.0, 20.0, 90.0);
    expandedWidth = clean(expandedWidth, 355.0, 180.0, 480.0);
    expandedHeight = clean(expandedHeight, 160.0, 60.0, 350.0);
    topMargin = clean(topMargin, 12.0, -15.0, 150.0);
    cornerRadius = clean(cornerRadius, 23.0, 0.0, 50.0);
    idleWidth = clean(idleWidth, 110.0, 40.0, 300.0);
    idleHeight = clean(idleHeight, 32.0, 10.0, 60.0);
  }
}
