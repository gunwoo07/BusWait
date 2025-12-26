import React, { useState, useEffect, useRef } from 'react';
import { StyleSheet, View, TouchableOpacity, Text, Alert } from 'react-native';
import * as Notifications from 'expo-notifications';
import * as TaskManager from 'expo-task-manager';
import * as BackgroundFetch from 'expo-background-fetch';

// 1. 백그라운드 작업 이름 정의
const BUS_CHECK_TASK = 'BACKGROUND_BUS_CHECK';

// 2. 알림 표시 설정 (앱이 켜져 있을 때도 알림이 오게 함)
Notifications.setNotificationHandler({
  handleNotification: async () => ({
    shouldShowAlert: true,
    shouldPlaySound: true,
    shouldSetBadge: false,
  }),
});

// 3. 백그라운드 태스크 정의 (컴포넌트 외부 필수)
TaskManager.defineTask(BUS_CHECK_TASK, async () => {
  try {
    const url = `http://ws.bus.go.kr/api/rest/buspos/getBusPosByRouteSt?ServiceKey=e1c13475d32b3f2cbe1b5934b52d2f3e4c35664005677b4729d69a316c22f7f5&busRouteId=120900001&startOrd=14&endOrd=15&resultType=json`;
    const response = await fetch(url);
    const data = await response.json();
    const busList = data.msgBody?.itemList;

    if (Array.isArray(busList) && busList.length > 0) {
      // 버스 발견 시 푸시 알림 발송
      await Notifications.scheduleNotificationAsync({
        content: {
          title: "버스 도착! 🚌",
          body: "지정된 구간에 버스가 진입했습니다. 지금 나가세요!",
          sound: true, // 시스템 기본 알림음
        },
        trigger: null, // 즉시 발송
      });
      return BackgroundFetch.BackgroundFetchResult.NewData;
    }
    return BackgroundFetch.BackgroundFetchResult.NoData;
  } catch (_) {
    return BackgroundFetch.BackgroundFetchResult.Failed;
  }
});

export default function App() {
  const [isMonitoring, setIsMonitoring] = useState(false);

  useEffect(() => {
    // 앱 시작 시 알림 권한 요청
    const requestPermissions = async () => {
      const { status } = await Notifications.requestPermissionsAsync();
      if (status !== 'granted') {
        Alert.alert('권한 거부', '알림 권한이 없으면 백그라운드 알람을 받을 수 없습니다.');
      }
    };
    requestPermissions();
    checkTaskStatus();
  }, []);

  // 현재 백그라운드 작업이 돌아가고 있는지 확인
  const checkTaskStatus = async () => {
    const registered = await TaskManager.isTaskRegisteredAsync(BUS_CHECK_TASK);
    setIsMonitoring(registered);
  };

  const handlePress = async () => {
    if (!isMonitoring) {
      await startBackgroundFetch();
    } else {
      await stopBackgroundFetch();
    }
  };

  // 백그라운드 모니터링 시작
  const startBackgroundFetch = async () => {
    try {
      await BackgroundFetch.registerTaskAsync(BUS_CHECK_TASK, {
        minimumInterval: 60, // 최소 간격 (초 단위, OS가 주기를 자동 조절함)
        stopOnTerminate: false, // 앱 종료 후에도 유지
        startOnBoot: true, // 재부팅 시 자동 시작
      });
      setIsMonitoring(true);
      Alert.alert("알림", "백그라운드 감시를 시작합니다.");
    } catch (err) {
      console.error("Task 등록 실패:", err);
    }
  };

  // 백그라운드 모니터링 중단
  const stopBackgroundFetch = async () => {
    await BackgroundFetch.unregisterTaskAsync(BUS_CHECK_TASK);
    setIsMonitoring(false);
    Alert.alert("알림", "감시를 중단했습니다.");
  };

  return (
    <View style={styles.container}>
      <TouchableOpacity 
        activeOpacity={0.7}
        style={[styles.busButton, isMonitoring ? styles.red : styles.yellow]} 
        onPress={handlePress}
      >
        <Text style={styles.buttonText}>
          {isMonitoring ? "중단" : "시작"}
        </Text>
      </TouchableOpacity>
      
      <View style={styles.statusBox}>
        <Text style={styles.statusText}>
          상태: {isMonitoring ? "백그라운드에서 버스 찾는 중..." : "대기 중"}
        </Text>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, justifyContent: 'center', alignItems: 'center', backgroundColor: '#fff' },
  busButton: { width: 250, height: 250, borderRadius: 125, justifyContent: 'center', alignItems: 'center', elevation: 8 },
  yellow: { backgroundColor: '#FFD700' },
  red: { backgroundColor: '#FF4444' },
  buttonText: { fontSize: 28, fontWeight: 'bold', color: '#000' },
  statusBox: { marginTop: 40, padding: 15, backgroundColor: '#f0f0f0', borderRadius: 20 },
  statusText: { fontSize: 16, color: '#333', textAlign: 'center' }
});