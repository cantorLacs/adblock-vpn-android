# AdBlock VPN - Android Ad Blocking Application

A lightweight Android VPN application that blocks advertisements by intercepting network traffic and filtering known ad domains. Built with modern Android architecture and Material Design principles.

## 🛡️ Features

- **Real VPN Service**: Creates actual VPN connection to intercept all device traffic
- **Domain-Based Ad Blocking**: Uses comprehensive blacklist of 40+ known advertising domains
- **Background Operation**: Continues blocking ads even when app is in background
- **Modern UI**: Material Design interface with custom shield-themed icons
- **Real-Time Statistics**: Live packet processing and ad blocking counters
- **State Management**: Proper VPN connection state handling with visual indicators
- **Foreground Service**: Persistent notification for VPN status
- **Error Handling**: Comprehensive logging and error recovery

## 📱 Screenshots

The app features a clean, modern interface with:
- Shield icons representing different VPN states (connected, connecting, disconnected, error)
- Real-time statistics display
- Simple toggle switch for VPN control
- Status indicators with color coding

## 🏗️ Architecture

### Core Components

- **AdBlockVpnService**: Main VPN service that handles packet interception and ad blocking
- **VpnManager**: Manages VPN lifecycle and state changes
- **DomainBlacklistManager**: Maintains and checks against known ad domains
- **MainActivity**: User interface with real-time status updates

### Technical Stack

- **Language**: Kotlin
- **Minimum SDK**: Android 24 (Nougat 7.0)
- **Target SDK**: Android 34
- **Architecture**: MVVM with LiveData observers
- **UI**: Material Design Components
- **VPN**: Android VpnService API
- **Background Processing**: Foreground Service with notifications

## 🚀 Getting Started

### Prerequisites

- Android Studio Arctic Fox or newer
- Android SDK 24+
- Device or emulator running Android 7.0+

### Installation

1. Clone this repository:
   ```bash
   git clone https://github.com/yourusername/adblock-vpn-android.git
   ```

2. Open the project in Android Studio

3. Sync Gradle dependencies

4. Run the application on your device or emulator

### Building

```bash
# Debug build
./gradlew assembleDebug

# Release build
./gradlew assembleRelease

# Install to connected device
./gradlew installDebug
```

## 🔧 How It Works

1. **VPN Creation**: App creates a local VPN interface that captures all network traffic
2. **Packet Analysis**: Each network packet is analyzed to extract DNS queries and HTTP requests
3. **Domain Filtering**: Requested domains are checked against the ad blacklist
4. **Traffic Blocking**: Ad requests are blocked while legitimate traffic passes through
5. **Statistics Tracking**: Real-time counters for processed packets and blocked ads

### Ad Blocking Logic

The app uses a comprehensive domain blacklist including:
- `doubleclick.net` - Google ads
- `googlesyndication.com` - Google AdSense
- `googleadservices.com` - Google ad services
- `facebook.com/tr` - Facebook tracking
- And 30+ more known advertising domains

## 📋 Permissions Required

- **INTERNET**: Network access for VPN functionality
- **BIND_VPN_SERVICE**: Required for VPN service binding
- **FOREGROUND_SERVICE**: Background operation capability
- **POST_NOTIFICATIONS**: Display VPN status notifications

## 🎨 UI Components

### VPN States
- **🛡️ Connected**: Green shield with checkmark
- **⚡ Connecting**: Orange shield with loading dots
- **❌ Disconnected**: Gray shield with X mark
- **⚠️ Error**: Red shield with warning symbol

### Features
- Material Design switch for VPN control
- Real-time statistics display
- Color-coded status indicators
- Persistent notification with quick disconnect

## 🔍 Logging

The app includes comprehensive logging for debugging:

```kotlin
// Example log output
📊 [STATS-UPDATE] Processed: 150 packets, Blocked: 12 ads
🚫 [AD-BLOCKED] Domain blocked: doubleclick.net
🛡️ [VPN-STATE] Connected successfully
```

## 🛠️ Development

### Code Structure

```
app/src/main/java/com/lacs/addblocktest/
├── MainActivity.kt                 # Main UI controller
├── vpn/
│   ├── AdBlockVpnService.kt       # Core VPN service
│   ├── VpnManager.kt              # VPN lifecycle management
│   ├── VpnState.kt                # State definitions
│   └── DomainBlacklistManager.kt  # Ad domain filtering
└── ...
```

### Key Classes

- `AdBlockVpnService`: Extends VpnService, handles packet processing
- `VpnManager`: Singleton managing VPN operations and state
- `DomainBlacklistManager`: Static class with ad domain definitions
- `ServiceStatistics`: Data class for VPN statistics

## 📝 License

This project is licensed under the MIT License - see the LICENSE file for details.

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## 🐛 Known Issues

- Some system apps may bypass VPN filtering
- Battery optimization may affect background operation
- Requires manual VPN permission grant on first use

## 🔮 Future Enhancements

- Custom domain blacklist editing
- Whitelist functionality for trusted domains
- Advanced filtering rules and categories
- Usage analytics and reporting
- Multiple VPN server support

## 👨‍💻 Author

**LaSalle Internship Project**
- Email: [your-email@example.com]
- GitHub: [@yourusername]

## 📚 Acknowledgments

- Android VPN Service documentation
- Material Design guidelines
- Open source ad blocking filter lists
- Android development community