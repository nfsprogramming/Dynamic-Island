import 'package:flutter/material.dart';
import '../models/island_state.dart';

class IslandSimulator extends StatefulWidget {
  final IslandStateData state;
  final VoidCallback onDismiss;
  final VoidCallback onTogglePlayPause;

  const IslandSimulator({
    super.key,
    required this.state,
    required this.onDismiss,
    required this.onTogglePlayPause,
  });

  @override
  State<IslandSimulator> createState() => _IslandSimulatorState();
}

class _IslandSimulatorState extends State<IslandSimulator>
    with SingleTickerProviderStateMixin {
  bool _isExpanded = false;

  // Apple-like explosive stretch with rubber-band deceleration
  static const Curve fluidSpringCurve = Cubic(0.20, 1.35, 0.28, 1.0);
  static const Curve fluidCollapseCurve = Cubic(0.32, 0.0, 0.12, 1.0);

  @override
  void didUpdateWidget(covariant IslandSimulator oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.state.type != widget.state.type) {
      _isExpanded = false;
    }
  }

  void _toggleExpand() {
    if (widget.state.type == IslandStateType.idle) return;
    setState(() {
      _isExpanded = !_isExpanded;
    });
  }

  @override
  Widget build(BuildContext context) {
    final state = widget.state;
    final isIdle = state.type == IslandStateType.idle;

    double targetWidth = isIdle ? 110.0 : (_isExpanded ? 345.0 : 210.0);
    double targetHeight = isIdle ? 32.0 : (_isExpanded ? 160.0 : 46.0);
    double targetRadius = isIdle ? 16.0 : (_isExpanded ? 26.0 : 23.0);

    return Center(
      child: GestureDetector(
        onTap: _toggleExpand,
        onVerticalDragEnd: (details) {
          if (details.primaryVelocity != null &&
              details.primaryVelocity! < -100) {
            widget.onDismiss();
          }
        },
        child: AnimatedContainer(
          duration: Duration(milliseconds: _isExpanded ? 420 : 340),
          curve: _isExpanded ? fluidSpringCurve : fluidCollapseCurve,
          width: targetWidth,
          height: targetHeight,
          padding: EdgeInsets.symmetric(
            horizontal: _isExpanded ? 16.0 : 12.0,
            vertical: _isExpanded ? 14.0 : 6.0,
          ),
          decoration: BoxDecoration(
            color: Colors.black,
            borderRadius: BorderRadius.circular(targetRadius),
            boxShadow: [
              BoxShadow(
                color: Colors.black.withValues(alpha: 0.65),
                blurRadius: 20,
                spreadRadius: 2,
                offset: const Offset(0, 6),
              ),
            ],
            border: Border.all(
              color: Colors.white.withValues(alpha: 0.10),
              width: 1,
            ),
          ),
          child: AnimatedSwitcher(
            duration: const Duration(milliseconds: 240),
            switchInCurve: Curves.easeOutCubic,
            switchOutCurve: Curves.easeInCubic,
            transitionBuilder: (child, animation) {
              return FadeTransition(
                opacity: animation,
                child: ScaleTransition(
                  scale: Tween<double>(begin: 0.94, end: 1.0).animate(animation),
                  child: child,
                ),
              );
            },
            child: _buildIslandContent(state, _isExpanded),
          ),
        ),
      ),
    );
  }

  Widget _buildIslandContent(IslandStateData state, bool isExpanded) {
    if (state.type == IslandStateType.idle) {
      return Row(
        key: const ValueKey('idle'),
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Container(
            width: 10,
            height: 10,
            decoration: const BoxDecoration(
              color: Color(0xFF1C1C1E),
              shape: BoxShape.circle,
            ),
          ),
          const SizedBox(width: 8),
          Text(
            'Ready',
            style: TextStyle(fontFamily: "Inter",
              fontSize: 11,
              fontWeight: FontWeight.w500,
              color: Colors.white38,
            ),
          ),
        ],
      );
    }

    if (isExpanded) {
      return _buildExpandedView(state);
    } else {
      return _buildCompactView(state);
    }
  }

  Widget _buildCompactView(IslandStateData state) {
    return Row(
      key: ValueKey('compact_${state.type.name}'),
      children: [
        _buildCompactLeading(state),
        const SizedBox(width: 8),
        Expanded(
          child: Text(
            state.title,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: TextStyle(fontFamily: "Inter",
              fontSize: 12,
              fontWeight: FontWeight.w600,
              color: Colors.white,
            ),
          ),
        ),
        const SizedBox(width: 6),
        _buildCompactTrailing(state),
      ],
    );
  }

  Widget _buildCompactLeading(IslandStateData state) {
    switch (state.type) {
      case IslandStateType.notification:
        return Container(
          width: 26,
          height: 26,
          decoration: const BoxDecoration(
            color: Color(0xFF25D366),
            shape: BoxShape.circle,
          ),
          child: const Icon(Icons.chat_bubble_rounded, size: 14, color: Colors.white),
        );
      case IslandStateType.media:
        return Container(
          width: 26,
          height: 26,
          decoration: BoxDecoration(
            color: const Color(0xFF1DB954),
            borderRadius: BorderRadius.circular(6),
          ),
          child: const Icon(Icons.music_note_rounded, size: 16, color: Colors.white),
        );
      case IslandStateType.call:
        return Container(
          width: 26,
          height: 26,
          decoration: const BoxDecoration(
            color: Color(0xFF30D158),
            shape: BoxShape.circle,
          ),
          child: const Icon(Icons.phone_rounded, size: 14, color: Colors.white),
        );
      case IslandStateType.idle:
        return const SizedBox.shrink();
    }
  }

  Widget _buildCompactTrailing(IslandStateData state) {
    switch (state.type) {
      case IslandStateType.notification:
        return Container(
          width: 8,
          height: 8,
          decoration: const BoxDecoration(
            color: Color(0xFF0A84FF),
            shape: BoxShape.circle,
          ),
        );
      case IslandStateType.media:
        return Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            _buildWaveBar(12, true),
            const SizedBox(width: 2),
            _buildWaveBar(16, false),
            const SizedBox(width: 2),
            _buildWaveBar(10, true),
          ],
        );
      case IslandStateType.call:
        return Text(
          state.time,
          style: TextStyle(fontFamily: "Inter",
            fontSize: 11,
            fontWeight: FontWeight.w600,
            color: const Color(0xFF30D158),
          ),
        );
      case IslandStateType.idle:
        return const SizedBox.shrink();
    }
  }

  Widget _buildWaveBar(double height, bool high) {
    return Container(
      width: 2.5,
      height: widget.state.isPlaying ? height : 6,
      decoration: BoxDecoration(
        color: const Color(0xFF1DB954),
        borderRadius: BorderRadius.circular(2),
      ),
    );
  }

  Widget _buildExpandedView(IslandStateData state) {
    switch (state.type) {
      case IslandStateType.notification:
        return Column(
          key: const ValueKey('expanded_notif'),
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Container(
                  width: 32,
                  height: 32,
                  decoration: const BoxDecoration(
                    color: Color(0xFF25D366),
                    shape: BoxShape.circle,
                  ),
                  child: const Icon(Icons.chat_bubble_rounded,
                      size: 16, color: Colors.white),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: Text(
                    state.title,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: TextStyle(fontFamily: "Inter",
                      fontSize: 14,
                      fontWeight: FontWeight.w700,
                      color: Colors.white,
                    ),
                  ),
                ),
                Text(
                  state.time,
                  style: TextStyle(fontFamily: "Inter",
                    fontSize: 11,
                    color: Colors.white38,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 12),
            Text(
              state.subtitle,
              maxLines: 3,
              overflow: TextOverflow.ellipsis,
              style: TextStyle(fontFamily: "Inter",
                fontSize: 13,
                color: const Color(0xFFD1D1D6),
                height: 1.35,
              ),
            ),
          ],
        );

      case IslandStateType.media:
        return Column(
          key: const ValueKey('expanded_media'),
          children: [
            Row(
              children: [
                Container(
                  width: 52,
                  height: 52,
                  decoration: BoxDecoration(
                    gradient: const LinearGradient(
                      colors: [Color(0xFF8E2DE2), Color(0xFF4A00E0)],
                    ),
                    borderRadius: BorderRadius.circular(12),
                  ),
                  child: const Icon(Icons.album_rounded,
                      size: 32, color: Colors.white),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        state.title,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(fontFamily: "Inter",
                          fontSize: 15,
                          fontWeight: FontWeight.w700,
                          color: Colors.white,
                        ),
                      ),
                      const SizedBox(height: 2),
                      Text(
                        state.subtitle,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(fontFamily: "Inter",
                          fontSize: 12,
                          color: Colors.white54,
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
            const Spacer(),
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceEvenly,
              children: [
                IconButton(
                  icon: const Icon(Icons.skip_previous_rounded,
                      color: Colors.white, size: 24),
                  onPressed: () {},
                ),
                Container(
                  width: 44,
                  height: 44,
                  decoration: const BoxDecoration(
                    color: Colors.white,
                    shape: BoxShape.circle,
                  ),
                  child: IconButton(
                    icon: Icon(
                      state.isPlaying
                          ? Icons.pause_rounded
                          : Icons.play_arrow_rounded,
                      color: Colors.black,
                      size: 26,
                    ),
                    onPressed: widget.onTogglePlayPause,
                  ),
                ),
                IconButton(
                  icon: const Icon(Icons.skip_next_rounded,
                      color: Colors.white, size: 24),
                  onPressed: () {},
                ),
              ],
            ),
          ],
        );

      case IslandStateType.call:
        return Column(
          key: const ValueKey('expanded_call'),
          children: [
            Text(
              state.title,
              style: TextStyle(fontFamily: "Inter",
                fontSize: 16,
                fontWeight: FontWeight.w700,
                color: Colors.white,
              ),
            ),
            const SizedBox(height: 2),
            Text(
              '${state.subtitle} â€¢ ${state.time}',
              style: TextStyle(fontFamily: "Inter",
                fontSize: 12,
                color: const Color(0xFF30D158),
              ),
            ),
            const Spacer(),
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceEvenly,
              children: [
                ElevatedButton.icon(
                  onPressed: widget.onDismiss,
                  style: ElevatedButton.styleFrom(
                    backgroundColor: const Color(0xFFFF453A),
                    padding: const EdgeInsets.symmetric(
                        horizontal: 20, vertical: 10),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(20),
                    ),
                  ),
                  icon: const Icon(Icons.call_end_rounded,
                      size: 18, color: Colors.white),
                  label: Text('End',
                      style: TextStyle(fontFamily: "Inter",
                          color: Colors.white, fontWeight: FontWeight.w600)),
                ),
                ElevatedButton.icon(
                  onPressed: () {},
                  style: ElevatedButton.styleFrom(
                    backgroundColor: const Color(0xFF30D158),
                    padding: const EdgeInsets.symmetric(
                        horizontal: 20, vertical: 10),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(20),
                    ),
                  ),
                  icon: const Icon(Icons.phone_rounded,
                      size: 18, color: Colors.white),
                  label: Text('Answer',
                      style: TextStyle(fontFamily: "Inter",
                          color: Colors.white, fontWeight: FontWeight.w600)),
                ),
              ],
            ),
          ],
        );

      case IslandStateType.idle:
        return const SizedBox.shrink();
    }
  }
}
