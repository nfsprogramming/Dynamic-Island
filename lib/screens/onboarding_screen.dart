import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import '../services/dynamic_island_channel.dart';
import '../widgets/glass_card.dart';
import '../widgets/permission_tile.dart';

class OnboardingScreen extends StatefulWidget {
  final VoidCallback onCompleted;

  const OnboardingScreen({super.key, required this.onCompleted});

  @override
  State<OnboardingScreen> createState() => _OnboardingScreenState();
}

class _OnboardingScreenState extends State<OnboardingScreen>
    with WidgetsBindingObserver {
  bool _overlayGranted = false;
  bool _notificationGranted = false;
  bool _batteryGranted = false;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _refreshPermissions();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      _refreshPermissions();
    }
  }

  Future<void> _refreshPermissions() async {
    final perms = await DynamicIslandChannel.checkPermissions();
    if (mounted) {
      setState(() {
        _overlayGranted = perms['overlay'] ?? false;
        _notificationGranted = perms['notificationListener'] ?? false;
        _batteryGranted = perms['batteryOptimization'] ?? false;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final allRequiredGranted = _overlayGranted;

    return Scaffold(
      backgroundColor: const Color(0xFF0D0D11),
      body: SafeArea(
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 20.0, vertical: 16.0),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const SizedBox(height: 12),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                decoration: BoxDecoration(
                  color: const Color(0xFF0A84FF).withValues(alpha: 0.15),
                  borderRadius: BorderRadius.circular(20),
                  border: Border.all(
                    color: const Color(0xFF0A84FF).withValues(alpha: 0.3),
                  ),
                ),
                child: Text(
                  'SYSTEM SETUP',
                  style: GoogleFonts.inter(
                    fontSize: 11,
                    fontWeight: FontWeight.w700,
                    letterSpacing: 1.2,
                    color: const Color(0xFF0A84FF),
                  ),
                ),
              ),
              const SizedBox(height: 16),
              Text(
                'Setup Dynamic Island',
                style: GoogleFonts.inter(
                  fontSize: 28,
                  fontWeight: FontWeight.w800,
                  color: Colors.white,
                  letterSpacing: -0.5,
                ),
              ),
              const SizedBox(height: 8),
              Text(
                'Grant permissions to allow the floating notification pill to render and listen for background events.',
                style: GoogleFonts.inter(
                  fontSize: 14,
                  color: Colors.white60,
                  height: 1.4,
                ),
              ),
              const SizedBox(height: 24),

              Expanded(
                child: ListView(
                  physics: const BouncingScrollPhysics(),
                  children: [
                    PermissionTile(
                      step: 1,
                      title: 'Display Over Other Apps',
                      description:
                          'Essential. Allows Dynamic Island to float on top of your screen and applications.',
                      icon: Icons.layers_rounded,
                      isGranted: _overlayGranted,
                      onRequest: () =>
                          DynamicIslandChannel.requestOverlayPermission(),
                    ),
                    PermissionTile(
                      step: 2,
                      title: 'Notification Access',
                      description:
                          'Captures incoming WhatsApp, SMS, and app notifications into the Dynamic Island.',
                      icon: Icons.notifications_active_rounded,
                      isGranted: _notificationGranted,
                      onRequest: () => DynamicIslandChannel
                          .requestNotificationListenerPermission(),
                    ),
                    PermissionTile(
                      step: 3,
                      title: 'Battery Optimization Exemption',
                      description:
                          'Prevents Android OEM task killers from terminating the 24/7 background overlay.',
                      icon: Icons.battery_charging_full_rounded,
                      isGranted: _batteryGranted,
                      onRequest: () =>
                          DynamicIslandChannel.requestBatteryOptimization(),
                    ),
                  ],
                ),
              ),

              GlassCard(
                padding: const EdgeInsets.all(12),
                borderRadius: 20,
                child: SizedBox(
                  width: double.infinity,
                  height: 52,
                  child: ElevatedButton(
                    onPressed: allRequiredGranted
                        ? widget.onCompleted
                        : () => DynamicIslandChannel.requestOverlayPermission(),
                    style: ElevatedButton.styleFrom(
                      backgroundColor: allRequiredGranted
                          ? const Color(0xFF0A84FF)
                          : const Color(0xFF2C2C2E),
                      foregroundColor: Colors.white,
                      elevation: 0,
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(14),
                      ),
                    ),
                    child: Text(
                      allRequiredGranted
                          ? 'Enter Control Center'
                          : 'Grant Overlay Permission (Step 1)',
                      style: GoogleFonts.inter(
                        fontSize: 15,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
