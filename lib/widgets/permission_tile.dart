import 'package:flutter/material.dart';
import 'glass_card.dart';

class PermissionTile extends StatelessWidget {
  final int step;
  final String title;
  final String description;
  final IconData icon;
  final bool isGranted;
  final VoidCallback onRequest;

  const PermissionTile({
    super.key,
    required this.step,
    required this.title,
    required this.description,
    required this.icon,
    required this.isGranted,
    required this.onRequest,
  });

  @override
  Widget build(BuildContext context) {
    return GlassCard(
      margin: const EdgeInsets.only(bottom: 14),
      backgroundColor: isGranted
          ? const Color(0xFF13221B).withValues(alpha: 0.9)
          : const Color(0xFF1E1E24).withValues(alpha: 0.9),
      borderColor: isGranted
          ? const Color(0xFF30D158).withValues(alpha: 0.3)
          : Colors.white.withValues(alpha: 0.08),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.center,
        children: [
          Container(
            width: 44,
            height: 44,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              color: isGranted
                  ? const Color(0xFF30D158).withValues(alpha: 0.15)
                  : const Color(0xFF0A84FF).withValues(alpha: 0.15),
            ),
            child: Icon(
              isGranted ? Icons.check_circle_rounded : icon,
              color: isGranted ? const Color(0xFF30D158) : const Color(0xFF0A84FF),
              size: 22,
            ),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Text(
                      'Step $step â€¢ ',
                      style: TextStyle(fontFamily: "Inter",
                        fontSize: 12,
                        fontWeight: FontWeight.w600,
                        color: Colors.white54,
                      ),
                    ),
                    Text(
                      title,
                      style: TextStyle(fontFamily: "Inter",
                        fontSize: 15,
                        fontWeight: FontWeight.w600,
                        color: Colors.white,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 4),
                Text(
                  description,
                  style: TextStyle(fontFamily: "Inter",
                    fontSize: 12,
                    color: Colors.white60,
                    height: 1.3,
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(width: 10),
          ElevatedButton(
            onPressed: onRequest,
            style: ElevatedButton.styleFrom(
              backgroundColor: isGranted
                  ? const Color(0xFF30D158).withValues(alpha: 0.2)
                  : const Color(0xFF0A84FF),
              foregroundColor: Colors.white,
              elevation: 0,
              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(12),
              ),
            ),
            child: Text(
              isGranted ? 'Active' : 'Enable',
              style: TextStyle(fontFamily: "Inter",
                fontSize: 12,
                fontWeight: FontWeight.w600,
                color: isGranted ? const Color(0xFF30D158) : Colors.white,
              ),
            ),
          ),
        ],
      ),
    );
  }
}
