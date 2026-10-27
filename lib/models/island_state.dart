enum IslandStateType {
  idle,
  notification,
  media,
  call,
}

class IslandStateData {
  final IslandStateType type;
  final String title;
  final String subtitle;
  final bool isPlaying;
  final String iconName;
  final String time;

  const IslandStateData({
    required this.type,
    this.title = '',
    this.subtitle = '',
    this.isPlaying = false,
    this.iconName = '',
    this.time = '',
  });

  static const idle = IslandStateData(type: IslandStateType.idle);

  static const sampleNotification = IslandStateData(
    type: IslandStateType.notification,
    title: 'WhatsApp • Alex Miller',
    subtitle: 'Hey! Are we still on for the project review today?',
    iconName: 'chat',
    time: 'Now',
  );

  static const sampleMedia = IslandStateData(
    type: IslandStateType.media,
    title: 'Starboy',
    subtitle: 'The Weeknd ft. Daft Punk',
    isPlaying: true,
    iconName: 'music',
  );

  static const sampleCall = IslandStateData(
    type: IslandStateType.call,
    title: 'Sarah Jenkins',
    subtitle: 'Incoming WhatsApp Call...',
    iconName: 'phone',
    time: '00:18',
  );
}
