import 'package:flutter/material.dart';
import '../models/island_settings.dart';
import '../models/island_state.dart';
import '../services/dynamic_island_channel.dart';
import '../widgets/glass_card.dart';
import '../widgets/island_simulator.dart';

class SettingsScreen extends StatefulWidget {
  final IslandSettings settings;
  final Function(IslandSettings) onSettingsChanged;

  const SettingsScreen({
    super.key,
    required this.settings,
    required this.onSettingsChanged,
  });

  @override
  State<SettingsScreen> createState() => _SettingsScreenState();
}

class _SettingsScreenState extends State<SettingsScreen> {
  late IslandSettings _settings;
  IslandStateData _previewState = IslandStateData.sampleNotification;

  @override
  void initState() {
    super.initState();
    _settings = widget.settings;
  }

  void _update() {
    widget.onSettingsChanged(_settings);
    _settings.save();
    DynamicIslandChannel.updateSettings(_settings);
    setState(() {});
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFF0D0D11),
      appBar: AppBar(
        backgroundColor: Colors.transparent,
        elevation: 0,
        leading: IconButton(
          icon: const Icon(Icons.arrow_back_ios_new_rounded,
              color: Colors.white, size: 20),
          onPressed: () => Navigator.of(context).pop(),
        ),
        title: Text(
          'Cutout & Sizing Calibration',
          style: TextStyle(fontFamily: "Inter",
            fontSize: 17,
            fontWeight: FontWeight.w700,
            color: Colors.white,
          ),
        ),
      ),
      body: ListView(
        padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 12),
        physics: const BouncingScrollPhysics(),
        children: [
          // Live Preview Area
          GlassCard(
            padding: const EdgeInsets.all(16),
            borderRadius: 20,
            child: Column(
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text(
                      'LIVE PREVIEW',
                      style: TextStyle(fontFamily: "Inter",
                        fontSize: 11,
                        fontWeight: FontWeight.w700,
                        letterSpacing: 1.1,
                        color: Colors.white54,
                      ),
                    ),
                    Row(
                      children: [
                        _buildStateChip('Alert', IslandStateData.sampleNotification),
                        const SizedBox(width: 6),
                        _buildStateChip('Music', IslandStateData.sampleMedia),
                        const SizedBox(width: 6),
                        _buildStateChip('Idle', IslandStateData.idle),
                      ],
                    ),
                  ],
                ),
                const SizedBox(height: 16),
                SizedBox(
                  height: 140,
                  child: IslandSimulator(
                    state: _previewState,
                    onDismiss: () {
                      setState(() => _previewState = IslandStateData.idle);
                    },
                    onTogglePlayPause: () {
                      if (_previewState.type == IslandStateType.media) {
                        setState(() {
                          _previewState = IslandStateData(
                            type: IslandStateType.media,
                            title: _previewState.title,
                            subtitle: _previewState.subtitle,
                            isPlaying: !_previewState.isPlaying,
                          );
                        });
                      }
                    },
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 20),

          // Hide When Idle Toggle Card
          GlassCard(
            borderRadius: 18,
            backgroundColor: _settings.hideWhenIdle
                ? const Color(0xFF13221B).withValues(alpha: 0.85)
                : const Color(0xFF1A1A22).withValues(alpha: 0.85),
            borderColor: _settings.hideWhenIdle
                ? const Color(0xFF30D158).withValues(alpha: 0.3)
                : Colors.white.withValues(alpha: 0.08),
            child: Row(
              children: [
                Container(
                  width: 40,
                  height: 40,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    color: _settings.hideWhenIdle
                        ? const Color(0xFF30D158).withValues(alpha: 0.15)
                        : const Color(0xFF0A84FF).withValues(alpha: 0.15),
                  ),
                  child: Icon(
                    _settings.hideWhenIdle
                        ? Icons.visibility_off_rounded
                        : Icons.visibility_rounded,
                    color: _settings.hideWhenIdle
                        ? const Color(0xFF30D158)
                        : const Color(0xFF0A84FF),
                    size: 20,
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        'Hide When Idle',
                        style: TextStyle(fontFamily: "Inter",
                          fontSize: 15,
                          fontWeight: FontWeight.w700,
                          color: Colors.white,
                        ),
                      ),
                      const SizedBox(height: 2),
                      Text(
                        _settings.hideWhenIdle
                            ? 'Invisible when idle. Springs open only on alerts/music/calls.'
                            : 'Always visible as a camera camouflage pill.',
                        style: TextStyle(fontFamily: "Inter",
                          fontSize: 11.5,
                          color: Colors.white60,
                        ),
                      ),
                    ],
                  ),
                ),
                Switch(
                  value: _settings.hideWhenIdle,
                  activeThumbColor: const Color(0xFF30D158),
                  activeTrackColor: const Color(0xFF30D158).withValues(alpha: 0.4),
                  onChanged: (val) {
                    _settings.hideWhenIdle = val;
                    _update();
                  },
                ),
              ],
            ),
          ),
          const SizedBox(height: 20),

          // Alignment Picker
          Text(
            'CAMERA CUTOUT POSITION',
            style: TextStyle(fontFamily: "Inter",
              fontSize: 12,
              fontWeight: FontWeight.w700,
              letterSpacing: 1.1,
              color: Colors.white54,
            ),
          ),
          const SizedBox(height: 10),
          Row(
            children: [
              _buildAlignmentOption(
                  'Center Pill', CutoutAlignment.center, Icons.align_horizontal_center_rounded),
              const SizedBox(width: 8),
              _buildAlignmentOption(
                  'Left Hole', CutoutAlignment.left, Icons.align_horizontal_left_rounded),
              const SizedBox(width: 8),
              _buildAlignmentOption(
                  'Right Hole', CutoutAlignment.right, Icons.align_horizontal_right_rounded),
            ],
          ),

          const SizedBox(height: 24),
          Text(
            'WIDE SIZING & POSITION CONTROLS (DP)',
            style: TextStyle(fontFamily: "Inter",
              fontSize: 12,
              fontWeight: FontWeight.w700,
              letterSpacing: 1.1,
              color: Colors.white54,
            ),
          ),
          const SizedBox(height: 12),

          _buildSliderCard(
            title: 'Top Offset Margin',
            value: _settings.topMargin,
            min: -15,
            max: 150,
            unit: 'dp',
            onChanged: (v) {
              _settings.topMargin = v;
              _update();
            },
          ),
          _buildSliderCard(
            title: 'Compact Pill Width',
            value: _settings.compactWidth,
            min: 60,
            max: 420,
            unit: 'dp',
            onChanged: (v) {
              _settings.compactWidth = v;
              _update();
            },
          ),
          _buildSliderCard(
            title: 'Compact Pill Height',
            value: _settings.compactHeight,
            min: 20,
            max: 90,
            unit: 'dp',
            onChanged: (v) {
              _settings.compactHeight = v;
              _update();
            },
          ),
          _buildSliderCard(
            title: 'Expanded Card Width',
            value: _settings.expandedWidth,
            min: 180,
            max: 480,
            unit: 'dp',
            onChanged: (v) {
              _settings.expandedWidth = v;
              _update();
            },
          ),
          _buildSliderCard(
            title: 'Expanded Card Height',
            value: _settings.expandedHeight,
            min: 60,
            max: 350,
            unit: 'dp',
            onChanged: (v) {
              _settings.expandedHeight = v;
              _update();
            },
          ),
          _buildSliderCard(
            title: 'Corner Radius',
            value: _settings.cornerRadius,
            min: 0,
            max: 50,
            unit: 'dp',
            onChanged: (v) {
              _settings.cornerRadius = v;
              _update();
            },
          ),
          if (!_settings.hideWhenIdle) ...[
            _buildSliderCard(
              title: 'Idle Pill Width',
              value: _settings.idleWidth,
              min: 40,
              max: 300,
              unit: 'dp',
              onChanged: (v) {
                _settings.idleWidth = v;
                _update();
              },
            ),
            _buildSliderCard(
              title: 'Idle Pill Height',
              value: _settings.idleHeight,
              min: 10,
              max: 60,
              unit: 'dp',
              onChanged: (v) {
                _settings.idleHeight = v;
                _update();
              },
            ),
          ],

          const SizedBox(height: 20),
          GlassCard(
            padding: const EdgeInsets.all(16),
            backgroundColor: const Color(0xFF181820).withValues(alpha: 0.8),
            child: Row(
              children: [
                const Icon(Icons.auto_awesome_rounded,
                    color: Color(0xFF30D158), size: 20),
                const SizedBox(width: 12),
                Expanded(
                  child: Text(
                    'Fluid Apple-style spring animations are applied with soft bounce and instant real-time synchronization.',
                    style: TextStyle(fontFamily: "Inter",
                      fontSize: 12,
                      color: Colors.white70,
                      height: 1.3,
                    ),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 30),
        ],
      ),
    );
  }

  Widget _buildStateChip(String label, IslandStateData state) {
    final isSelected = _previewState.type == state.type;
    return GestureDetector(
      onTap: () {
        setState(() => _previewState = state);
      },
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
        decoration: BoxDecoration(
          color: isSelected
              ? const Color(0xFF0A84FF).withValues(alpha: 0.25)
              : Colors.white.withValues(alpha: 0.05),
          borderRadius: BorderRadius.circular(6),
          border: Border.all(
            color: isSelected
                ? const Color(0xFF0A84FF)
                : Colors.white.withValues(alpha: 0.08),
          ),
        ),
        child: Text(
          label,
          style: TextStyle(fontFamily: "Inter",
            fontSize: 10,
            fontWeight: FontWeight.w600,
            color: isSelected ? const Color(0xFF0A84FF) : Colors.white60,
          ),
        ),
      ),
    );
  }

  Widget _buildAlignmentOption(
      String label, CutoutAlignment alignment, IconData icon) {
    final isSelected = _settings.cutoutAlignment == alignment;

    return Expanded(
      child: GestureDetector(
        onTap: () {
          _settings.cutoutAlignment = alignment;
          _update();
        },
        child: Container(
          padding: const EdgeInsets.symmetric(vertical: 14),
          decoration: BoxDecoration(
            color: isSelected
                ? const Color(0xFF0A84FF).withValues(alpha: 0.2)
                : const Color(0xFF1A1A22),
            borderRadius: BorderRadius.circular(16),
            border: Border.all(
              color: isSelected
                  ? const Color(0xFF0A84FF)
                  : Colors.white.withValues(alpha: 0.08),
              width: 1.5,
            ),
          ),
          child: Column(
            children: [
              Icon(
                icon,
                color: isSelected ? const Color(0xFF0A84FF) : Colors.white60,
                size: 20,
              ),
              const SizedBox(height: 6),
              Text(
                label,
                style: TextStyle(fontFamily: "Inter",
                  fontSize: 11,
                  fontWeight:
                      isSelected ? FontWeight.w700 : FontWeight.w500,
                  color: isSelected ? Colors.white : Colors.white60,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildSliderCard({
    required String title,
    required double value,
    required double min,
    required double max,
    required String unit,
    required ValueChanged<double> onChanged,
  }) {
    return GlassCard(
      margin: const EdgeInsets.only(bottom: 12),
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                title,
                style: TextStyle(fontFamily: "Inter",
                  fontSize: 14,
                  fontWeight: FontWeight.w600,
                  color: Colors.white,
                ),
              ),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                decoration: BoxDecoration(
                  color: const Color(0xFF0A84FF).withValues(alpha: 0.15),
                  borderRadius: BorderRadius.circular(8),
                ),
                child: Text(
                  '${value.toStringAsFixed(0)} $unit',
                  style: TextStyle(fontFamily: "Inter",
                    fontSize: 12,
                    fontWeight: FontWeight.w700,
                    color: const Color(0xFF0A84FF),
                  ),
                ),
              ),
            ],
          ),
          SliderTheme(
            data: SliderTheme.of(context).copyWith(
              activeTrackColor: const Color(0xFF0A84FF),
              inactiveTrackColor: Colors.white12,
              thumbColor: Colors.white,
              overlayColor: const Color(0xFF0A84FF).withValues(alpha: 0.2),
              trackHeight: 4,
            ),
            child: Slider(
              value: value.clamp(min, max),
              min: min,
              max: max,
              onChanged: onChanged,
            ),
          ),
        ],
      ),
    );
  }
}
