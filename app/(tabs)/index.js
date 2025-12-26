import React, { useState, useEffect, useRef } from 'react';
import { StyleSheet, View, TouchableOpacity, Text, Alert } from 'react-native';
import { Audio } from 'expo-av';

export default function App() {
  const [mode, setMode] = useState(0); // 0: 대기, 1: 모니터링, 2: 도착
  const [sound, setSound] = useState(null);
  
  // 타이머와 모드 참조값을 관리 (오류 방지 핵심)
  const timerRef = useRef(null);
  const modeRef = useRef(0);

  // 1. 모드가 변경될 때마다 최신 값을 ref에 저장하고 로직 제어
  useEffect(() => {
    modeRef.current = mode;
    
    if (mode === 1) {
      startMonitoring();
    } else {
      // 모드가 0(대기)이나 2(도착)로 바뀌면 타이머를 즉시 끔
      if (timerRef.current) {
        clearTimeout(timerRef.current);
        timerRef.current = null;
      }
    }
  }, [mode]);

  // 2. 앱 종료 시 메모리 정리 (Cleanup)
  useEffect(() => {
    return () => {
      if (timerRef.current) clearTimeout(timerRef.current);
      if (sound) sound.unloadAsync();
    };
  }, [sound]);

  // 알람 소리 재생
  const playSound = async () => {
    try {
      if (sound) await sound.unloadAsync(); // 기존 소리가 있다면 해제
      const { sound: newSound } = await Audio.Sound.createAsync(
        require('@/assets/sounds/alarm.mp3'),
        { shouldPlay: true, isLooping: true }
      );
      setSound(newSound);
    } catch (error) {
      console.error("소리 재생 실패:", error);
    }
  };

  // 버튼 클릭 핸들러
  const handlePress = async () => {
    if (mode === 0) {
      setMode(1);
    } else if (mode === 1) {
      setMode(0);
    } else if (mode === 2) {
      if (sound) await sound.stopAsync(); // 알람 끄기
      setMode(0);
    }
  };

  // 모니터링 루프
  const startMonitoring = () => {
    const checkLoop = async () => {
      // 최신 모드값이 1이 아니면 루프를 즉시 종료
      if (modeRef.current !== 1) return;

      const busHere = await checkBusLocation();
      
      if (busHere) {
        setMode(2);
        await playSound();
        Alert.alert("도착", "버스가 지정 구간에 들어왔습니다!");
      } else {
        // 5초 간격으로 다시 확인
        timerRef.current = setTimeout(checkLoop, 10000);
      }
    };

    checkLoop();
  };

  // 버스 위치 확인 API 호출
  const checkBusLocation = async () => {
    const url = `http://ws.bus.go.kr/api/rest/buspos/getBusPosByRouteSt?ServiceKey=e1c13475d32b3f2cbe1b5934b52d2f3e4c35664005677b4729d69a316c22f7f5&busRouteId=120900001&startOrd=14&endOrd=15&resultType=json`;

    try {
      const response = await fetch(url);
      const data = await response.json();
      const busList = data.msgBody.itemList;
      return Array.isArray(busList) && busList.length > 0;
    } catch (error) {
      console.error("API 호출 오류:", error);
      return false;
    }
  };

  return (
    <View style={styles.container}>
      <TouchableOpacity 
        activeOpacity={0.7}
        style={[
          styles.busButton, 
          mode === 0 ? styles.yellow : mode === 1 ? styles.red : styles.green
        ]} 
        onPress={handlePress}
      >
        <Text style={styles.buttonText}>
          {mode === 0 ? "시작" : mode === 1 ? "중단" : "알람 끄기"}
        </Text>
      </TouchableOpacity>
      
      <View style={styles.statusBox}>
        <Text style={styles.statusText}>
          상태: {mode === 0 ? "대기 중" : mode === 1 ? "버스 확인 중..." : "버스 도착!"}
        </Text>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { 
    flex: 1, 
    justifyContent: 'center', 
    alignItems: 'center', 
    backgroundColor: '#fff' 
  },
  busButton: { 
    width: 250, 
    height: 250, 
    borderRadius: 125, 
    justifyContent: 'center', 
    alignItems: 'center', 
    elevation: 8,
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.3,
    shadowRadius: 4,
  },
  yellow: { backgroundColor: '#FFD700' },
  red: { backgroundColor: '#FF4444' },
  green: { backgroundColor: '#44FF44' },
  buttonText: { 
    fontSize: 28, 
    fontWeight: 'bold', 
    color: '#000' 
  },
  statusBox: { 
    marginTop: 40, 
    paddingVertical: 10, 
    paddingHorizontal: 20, 
    backgroundColor: '#f0f0f0', 
    borderRadius: 20 
  },
  statusText: { 
    fontSize: 16, 
    color: '#333' 
  }
});