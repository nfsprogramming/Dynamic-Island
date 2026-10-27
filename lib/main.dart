import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:google_fonts/google_fonts.dart';
import 'models/island_settings.dart';
import 'screens/home_screen.dart';
import 'screens/onboarding_screen.dart';
import 'services/dynamic_island_channel.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  SystemChrome.setSystemUIOverlayStyle(
    const SystemUiOverlayStyle(
      statusBarColor: Colors.transparent,
      statusBarIconBrightness: Brightness.light,
      systemNavigationBarColor: Color(0xFF0D0D11),
      systemNavigationBarIconBrightness: Brightness.light,
    ),
  );

  final settings = await IslandSettings.load();
  final perms = await DynamicIslandChannel.checkPermissions();
  final hasOverlay = perms['overlay'] == true;

  runApp(DynamicIslandApp(
    initialSettings: settings,
    hasOverlayPermission: hasOverlay,
  ));
}

class DynamicIslandApp extends StatefulWidget {
  final IslandSettings initialSettings;
  final bool hasOverlayPermission;

  const DynamicIslandApp({
    super.key,
    required this.initialSettings,
    required this.hasOverlayPermission,
  });

  @override
  State<DynamicIslandApp> createState() => _DynamicIslandAppState();
}

class _DynamicIslandAppState extends State<DynamicIslandApp> {
  late IslandSettings _settings;
  late bool _isOnboarding;

  @override
  void initState() {
    super.initState();
    _settings = widget.initialSettings;
    _isOnboarding = !widget.hasOverlayPermission;
  }

  void _onSettingsChanged(IslandSettings newSettings) {
    setState(() {
      _settings = newSettings;
    });
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Dynamic Island',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        brightness: Brightness.dark,
        scaffoldBackgroundColor: const Color(0xFF0D0D11),
        textTheme: GoogleFonts.interTextTheme(
          ThemeData(brightness: Brightness.dark).textTheme,
        ),
        colorScheme: const ColorScheme.dark(
          primary: Color(0xFF0A84FF),
          surface: Color(0xFF16161A),
        ),
      ),
      home: _isOnboarding
          ? OnboardingScreen(
              onCompleted: () {
                setState(() => _isOnboarding = false);
              },
            )
          : HomeScreen(
              settings: _settings,
              onSettingsChanged: _onSettingsChanged,
              onOpenPermissions: () {
                setState(() => _isOnboarding = true);
              },
            ),
    );
  }
}
