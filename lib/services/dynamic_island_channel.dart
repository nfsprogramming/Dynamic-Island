import 'package:flutter/services.dart';
import '../models/island_settings.dart';

class DynamicIslandChannel {
  static const MethodChannel _channel =
      MethodChannel('com.example.dynamic_island/channel');

  static Future<Map<String, bool>> checkPermissions() async {
    try {
      final result = await _channel.invokeMethod<Map>('checkPermissions');
      if (result != null) {
        return {
          'overlay': result['overlay'] == true,
          'notificationListener': result['notificationListener'] == true,
          'batteryOptimization': result['batteryOptimization'] == true,
        };
      }
    } catch (e) {
      // Ignored for simulator fallback
    }
    return {
      'overlay': false,
      'notificationListener': false,
      'batteryOptimization': false,
    };
  }

  static Future<void> requestOverlayPermission() async {
    try {
      await _channel.invokeMethod('requestOverlayPermission');
    } catch (_) {}
  }

  static Future<void> requestNotificationListenerPermission() async {
    try {
      await _channel.invokeMethod('requestNotificationListenerPermission');
    } catch (_) {}
  }

  static Future<void> requestBatteryOptimization() async {
    try {
      await _channel.invokeMethod('requestBatteryOptimization');
    } catch (_) {}
  }

  static Future<bool> isServiceRunning() async {
    try {
      final result = await _channel.invokeMethod<bool>('isServiceRunning');
      return result ?? false;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> startIslandService() async {
    try {
      final result = await _channel.invokeMethod<bool>('startIslandService');
      return result ?? false;
    } catch (_) {
      return false;
    }
  }

  static Future<bool> stopIslandService() async {
    try {
      final result = await _channel.invokeMethod<bool>('stopIslandService');
      return result ?? false;
    } catch (_) {
      return false;
    }
  }

  static Future<void> updateSettings(IslandSettings settings) async {
    try {
      await _channel.invokeMethod('updateSettings', settings.toMap());
    } catch (_) {}
  }

  static Future<void> testTriggerNotification({
    String title = 'WhatsApp • Alex Miller',
    String message = 'Hey! Are we still on for the project review today?',
  }) async {
    try {
      await _channel.invokeMethod('testTriggerNotification', {
        'title': title,
        'message': message,
      });
    } catch (_) {}
  }

  static Future<void> testTriggerMedia({
    String title = 'Starboy',
    String artist = 'The Weeknd ft. Daft Punk',
    bool isPlaying = true,
  }) async {
    try {
      await _channel.invokeMethod('testTriggerMedia', {
        'title': title,
        'artist': artist,
        'isPlaying': isPlaying,
      });
    } catch (_) {}
  }

  static Future<void> testTriggerCall({
    String caller = 'Sarah Jenkins',
    bool isOngoing = true,
  }) async {
    try {
      await _channel.invokeMethod('testTriggerCall', {
        'caller': caller,
        'isOngoing': isOngoing,
      });
    } catch (_) {}
  }

  static Future<void> testReset() async {
    try {
      await _channel.invokeMethod('testReset');
    } catch (_) {}
  }
}
