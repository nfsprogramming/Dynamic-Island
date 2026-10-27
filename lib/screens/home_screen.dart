import 'package:flutter/material.dart';
import '../models/island_settings.dart';
import '../models/island_state.dart';
import '../services/dynamic_island_channel.dart';
import '../widgets/glass_card.dart';
import '../widgets/island_simulator.dart';
import 'settings_screen.dart';

class HomeScreen extends StatefulWidget {
  final IslandSettings settings;
  final Function(IslandSettings) onSettingsChanged;
  final VoidCallback onOpenPermissions;

  const HomeScreen({
    super.key,
    required this.settings,
    required this.onSettingsChanged,
    required this.onOpenPermissions,
  });

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> with WidgetsBindingObserver {
  bool _isServiceRunning = false;
  IslandStateData _simulatedState = IslandStateData.idle;
  bool _isLoading = false;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _checkStatus();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      _checkStatus();
    }
  }

  Future<void> _checkStatus() async {
    final running = await DynamicIslandChannel.isServiceRunning();
    if (mounted) {
      setState(() {
        _isServiceRunning = running;
      });
    }
  }

  Future<void> _toggleService(bool value) async {
    setState(() => _isLoading = true);
    if (value) {
      final perms = await DynamicIslandChannel.checkPermissions();
      if (perms['overlay'] != true) {
        widget.onOpenPermissions();
        if (mounted) setState(() => _isLoading = false);
        return;
      }
      await DynamicIslandChannel.startIslandService();
      await DynamicIslandChannel.updateSettings(widget.settings);
    } else {
      await DynamicIslandChannel.stopIslandService();
    }
    await _checkStatus();
    if (mounted) setState(() => _isLoading = false);
  }

  void _updateSettings() {
    widget.onSettingsChanged(widget.settings);
    widget.settings.save();
    DynamicIslandChannel.updateSettings(widget.settings);
    setState(() {});
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFF0D0D11),
      body: SafeArea(
        child: SingleChildScrollView(
          physics: const BouncingScrollPhysics(),
          padding: const EdgeInsets.symmetric(horizontal: 20.0, vertical: 16.0),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              // Top Bar
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        'Dynamic Island',
                        style: TextStyle(fontFamily: "Inter",
                          fontSize: 22,
                          fontWeight: FontWeight.w800,
                          color: Colors.white,
                        ),
                      ),
                      Text(
                        'Persistent Overlay & Lockscreen',
                        style: TextStyle(fontFamily: "Inter",
                          fontSize: 12,
                          color: Colors.white54,
                        ),
                      ),
                    ],
                  ),
                  Row(
                    children: [
                      IconButton(
                        icon: const Icon(Icons.tune_rounded, color: Colors.white),
                        onPressed: () {
                          Navigator.of(context).push(
                            MaterialPageRoute(
                              builder: (_) => SettingsScreen(
                                settings: widget.settings,
                                onSettingsChanged: widget.onSettingsChanged,
                              ),
                            ),
                          );
                        },
                      ),
                      IconButton(
                        icon: const Icon(Icons.security_rounded,
                            color: Colors.white70),
                        onPressed: widget.onOpenPermissions,
                      ),
                    ],
                  ),
                ],
              ),
              const SizedBox(height: 20),

              // Live In-App Simulator Area
              GlassCard(
                padding: const EdgeInsets.all(20),
                borderRadius: 24,
                child: Column(
                  children: [
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text(
                          'INTERACTIVE PREVIEW',
                          style: TextStyle(fontFamily: "Inter",
                            fontSize: 11,
                            fontWeight: FontWeight.w700,
                            letterSpacing: 1.1,
                            color: Colors.white54,
                          ),
                        ),
                        Container(
                          padding: const EdgeInsets.symmetric(
                              horizontal: 8, vertical: 3),
                          decoration: BoxDecoration(
                            color: const Color(0xFF30D158).withValues(alpha: 0.15),
                            borderRadius: BorderRadius.circular(6),
                          ),
                          child: Text(
                            'Tap pill to expand',
                            style: TextStyle(fontFamily: "Inter",
                              fontSize: 10,
                              fontWeight: FontWeight.w600,
                              color: const Color(0xFF30D158),
                            ),
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 24),
                    // Island Simulator
                    SizedBox(
                      height: 180,
                      child: IslandSimulator(
                        state: _simulatedState,
                        onDismiss: () {
                          setState(() {
                            _simulatedState = IslandStateData.idle;
                          });
                          DynamicIslandChannel.testReset();
                        },
                        onTogglePlayPause: () {
                          if (_simulatedState.type == IslandStateType.media) {
                            setState(() {
                              _simulatedState = IslandStateData(
                                type: IslandStateType.media,
                                title: _simulatedState.title,
                                subtitle: _simulatedState.subtitle,
                                isPlaying: !_simulatedState.isPlaying,
                              );
                            });
                          }
                        },
                      ),
                    ),
                  ],
                ),
              ),

              const SizedBox(height: 16),

              // Foreground Service Master Switch Card
              GlassCard(
                borderRadius: 20,
                backgroundColor: _isServiceRunning
                    ? const Color(0xFF13281E).withValues(alpha: 0.85)
                    : const Color(0xFF1C1C24).withValues(alpha: 0.85),
                borderColor: _isServiceRunning
                    ? const Color(0xFF30D158).withValues(alpha: 0.4)
                    : Colors.white.withValues(alpha: 0.08),
                child: Row(
                  children: [
                    Container(
                      width: 48,
                      height: 48,
                      decoration: BoxDecoration(
                        shape: BoxShape.circle,
                        color: _isServiceRunning
                            ? const Color(0xFF30D158).withValues(alpha: 0.2)
                            : Colors.white.withValues(alpha: 0.05),
                      ),
                      child: Icon(
                        Icons.power_settings_new_rounded,
                        color: _isServiceRunning
                            ? const Color(0xFF30D158)
                            : Colors.white38,
                        size: 24,
                      ),
                    ),
                    const SizedBox(width: 14),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            _isServiceRunning
                                ? 'System Overlay Active'
                                : 'Overlay Inactive',
                            style: TextStyle(fontFamily: "Inter",
                              fontSize: 16,
                              fontWeight: FontWeight.w700,
                              color: Colors.white,
                            ),
                          ),
                          const SizedBox(height: 3),
                          Text(
                            _isServiceRunning
                                ? 'Floating 24/7 over apps & Lockscreen'
                                : 'Turn on to enable floating Dynamic Island',
                            style: TextStyle(fontFamily: "Inter",
                              fontSize: 12,
                              color: Colors.white60,
                            ),
                          ),
                        ],
                      ),
                    ),
                    Switch(
                      value: _isServiceRunning,
                      activeThumbColor: const Color(0xFF30D158),
                      activeTrackColor: const Color(0xFF30D158).withValues(alpha: 0.4),
                      onChanged: _isLoading ? null : _toggleService,
                    ),
                  ],
                ),
              ),

              const SizedBox(height: 12),

              // Quick Toggles Row (Hide when idle & Show on Lockscreen)
              Row(
                children: [
                  Expanded(
                    child: GlassCard(
                      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
                      borderRadius: 16,
                      child: Row(
                        children: [
                          Icon(
                            widget.settings.hideWhenIdle
                                ? Icons.visibility_off_rounded
                                : Icons.visibility_rounded,
                            color: widget.settings.hideWhenIdle
                                ? const Color(0xFF30D158)
                                : Colors.white60,
                            size: 18,
                          ),
                          const SizedBox(width: 8),
                          Expanded(
                            child: Text(
                              'Auto-Hide',
                              style: TextStyle(fontFamily: "Inter",
                                fontSize: 13,
                                fontWeight: FontWeight.w600,
                                color: Colors.white,
                              ),
                            ),
                          ),
                          Switch(
                            value: widget.settings.hideWhenIdle,
                            activeThumbColor: const Color(0xFF30D158),
                            activeTrackColor: const Color(0xFF30D158).withValues(alpha: 0.4),
                            onChanged: (v) {
                              widget.settings.hideWhenIdle = v;
                              _updateSettings();
                            },
                          ),
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: GlassCard(
                      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
                      borderRadius: 16,
                      child: Row(
                        children: [
                          Icon(
                            Icons.lock_rounded,
                            color: widget.settings.showOnLockscreen
                                ? const Color(0xFF0A84FF)
                                : Colors.white60,
                            size: 18,
                          ),
                          const SizedBox(width: 8),
                          Expanded(
                            child: Text(
                              'Lockscreen',
                              style: TextStyle(fontFamily: "Inter",
                                fontSize: 13,
                                fontWeight: FontWeight.w600,
                                color: Colors.white,
                              ),
                            ),
                          ),
                          Switch(
                            value: widget.settings.showOnLockscreen,
                            activeThumbColor: const Color(0xFF0A84FF),
                            activeTrackColor: const Color(0xFF0A84FF).withValues(alpha: 0.4),
                            onChanged: (v) {
                              widget.settings.showOnLockscreen = v;
                              _updateSettings();
                            },
                          ),
                        ],
                      ),
                    ),
                  ),
                ],
              ),

              const SizedBox(height: 24),
              Text(
                'TEST EVENT TRIGGERS',
                style: TextStyle(fontFamily: "Inter",
                  fontSize: 12,
                  fontWeight: FontWeight.w700,
                  letterSpacing: 1.1,
                  color: Colors.white54,
                ),
              ),
              const SizedBox(height: 12),

              // Test Triggers Grid
              Row(
                children: [
                  _buildTriggerCard(
                    title: 'WhatsApp Alert',
                    subtitle: '3.5s Preempt',
                    icon: Icons.chat_rounded,
                    accentColor: const Color(0xFF25D366),
                    onTap: () {
                      setState(() => _simulatedState =
                          IslandStateData.sampleNotification);
                      DynamicIslandChannel.testTriggerNotification();
                    },
                  ),
                  const SizedBox(width: 10),
                  _buildTriggerCard(
                    title: 'Spotify Track',
                    subtitle: 'Persistent Media',
                    icon: Icons.music_note_rounded,
                    accentColor: const Color(0xFF1DB954),
                    onTap: () {
                      setState(() =>
                          _simulatedState = IslandStateData.sampleMedia);
                      DynamicIslandChannel.testTriggerMedia();
                    },
                  ),
                ],
              ),
              const SizedBox(height: 10),
              Row(
                children: [
                  _buildTriggerCard(
                    title: 'Incoming Call',
                    subtitle: 'Priority 1 Call',
                    icon: Icons.phone_in_talk_rounded,
                    accentColor: const Color(0xFF0A84FF),
                    onTap: () {
                      setState(() =>
                          _simulatedState = IslandStateData.sampleCall);
                      DynamicIslandChannel.testTriggerCall();
                    },
                  ),
                  const SizedBox(width: 10),
                  _buildTriggerCard(
                    title: 'Reset to Idle',
                    subtitle: 'Clear Overlay',
                    icon: Icons.restart_alt_rounded,
                    accentColor: const Color(0xFFFF9F0A),
                    onTap: () {
                      setState(() =>
                          _simulatedState = IslandStateData.idle);
                      DynamicIslandChannel.testReset();
                    },
                  ),
                ],
              ),
              const SizedBox(height: 30),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildTriggerCard({
    required String title,
    required String subtitle,
    required IconData icon,
    required Color accentColor,
    required VoidCallback onTap,
  }) {
    return Expanded(
      child: GlassCard(
        onTap: onTap,
        padding: const EdgeInsets.all(14),
        borderRadius: 18,
        backgroundColor: const Color(0xFF191922).withValues(alpha: 0.85),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Container(
              width: 36,
              height: 36,
              decoration: BoxDecoration(
                color: accentColor.withValues(alpha: 0.15),
                borderRadius: BorderRadius.circular(10),
              ),
              child: Icon(icon, color: accentColor, size: 20),
            ),
            const SizedBox(height: 12),
            Text(
              title,
              style: TextStyle(fontFamily: "Inter",
                fontSize: 14,
                fontWeight: FontWeight.w700,
                color: Colors.white,
              ),
            ),
            const SizedBox(height: 2),
            Text(
              subtitle,
              style: TextStyle(fontFamily: "Inter",
                fontSize: 11,
                color: Colors.white54,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
