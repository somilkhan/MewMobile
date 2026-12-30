adb logcat -d | grep -E " mpv " | grep -iE "ffmpeg|http|40[0-9]|tls|header|user-agent|referer|option" | head -30 | cut -c1-300
