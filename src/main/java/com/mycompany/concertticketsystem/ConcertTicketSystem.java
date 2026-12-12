package com.mycompany.concertticketsystem;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Scanner;
import java.util.Set;
import java.util.Stack;

/**
 * ============================================================================
 * 專案名稱：TicketMaster 演唱會智慧搶票與即時劃位模擬系統
 * 課程資訊：資料結構期末分組作品（第六組）
 * 實作說明：綜合運用 Queue（佇列）、Map（字典）、Set（集合）、Stack（堆疊）
 *           與 List（清單）五大資料結構，模擬演唱會開賣排隊、即時劃位與退票釋出機制。
 * ============================================================================
 */
public class ConcertTicketSystem {

    // 1. 【佇列 Queue】模擬開賣時的線上排隊大廳（先進先出 FIFO）
    private static final Queue<String> waitingQueue = new LinkedList<>();

    // 2. 【字典 Map】儲存各票區名稱對應的「票價」與「即時剩餘張數」
    private static final Map<String, Integer> zonePriceMap = new LinkedHashMap<>();
    private static final Map<String, Integer> zoneStockMap = new LinkedHashMap<>();

    // 3. 【集合 Set】儲存所有已被購買的座位代號（如 A1、B2），實現 O(1) 快速防重複劃位驗證
    private static final Set<String> soldSeats = new HashSet<>();

    // 4. 【堆疊 Stack】儲存最新退票釋出的座位（後進先出 LIFO），優先釋出給候補搶票者
    private static final Stack<String> refundStack = new Stack<>();

    // 5. 【清單 List】依序記錄目前使用者已成功購買的票券明細
    private static final List<String> myTickets = new ArrayList<>();

    // 全場所有有效座位代號清單（用於驗證使用者輸入的座位是否存在）
    private static final List<String> ALL_VALID_SEATS = Arrays.asList(
            "A1", "A2", "A3", "A4", "A5",
            "B1", "B2", "B3", "B4", "B5",
            "C1", "C2", "C3", "C4", "C5"
    );

    // 記錄使用者是否已經通過排隊大廳，取得「購票入場資格」
    private static boolean hasTicketAccess = false;

    public static void main(String[] args) {
        // 設定標準輸出為 UTF-8，確保終端機中文與框線符號正常顯示不亂碼
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);

        // 初始化演唱會票區、預設已售出座位、排隊人潮與退票候補池
        initSystemData();

        boolean isRunning = true;
        while (isRunning) {
            printMainMenu();
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    handleQueueLobby(scanner);
                    break;
                case "2":
                    showZoneInfo();
                    break;
                case "3":
                    handleSeatSelection(scanner);
                    break;
                case "4":
                    handleRefundAndReclaim(scanner);
                    break;
                case "5":
                    showMyTickets();
                    break;
                case "0":
                    System.out.println("\n>> 感謝使用 TicketMaster 演唱會搶票模擬系統，祝您順利搶到本命神席！👋");
                    isRunning = false;
                    break;
                default:
                    System.out.println("\n>> [輸入錯誤] 請輸入 0 到 5 之間的數字代碼！\n");
            }
        }
        scanner.close();
    }

    /**
     * 初始化系統初始狀態：
     * 包含建立排隊人潮、設定三種票區價格與庫存、預設部分已售出座位與一筆退票候補
     */
    private static void initSystemData() {
        // 模擬開賣瞬間前面已有 4 位粉絲在佇列中排隊
        waitingQueue.offer("粉絲_小嫻");
        waitingQueue.offer("粉絲_小羽");
        waitingQueue.offer("粉絲_小彤");
        waitingQueue.offer("粉絲_小昊");

        // 設定各票區票價（使用 LinkedHashMap 保持顯示順序）
        zonePriceMap.put("搖滾VIP區 (A排)", 6800);
        zonePriceMap.put("一樓特區   (B排)", 5200);
        zonePriceMap.put("二樓看台區 (C排)", 3800);

        // 預設各區各有 5 個座位，扣除初始已售出座位後的剩餘張數
        soldSeats.addAll(Arrays.asList("A1", "A3", "B2", "B3", "B5", "C4"));
        zoneStockMap.put("搖滾VIP區 (A排)", 3); // 剩 A2, A4, A5
        zoneStockMap.put("一樓特區   (B排)", 2); // 剩 B1, B4
        zoneStockMap.put("二樓看台區 (C排)", 4); // 剩 C1, C2, C3, C5

        // 模擬退票候補池（Stack）中預先有一張剛被釋出的黃金座位
        refundStack.push("A1");
        soldSeats.remove("A1");
        zoneStockMap.put("搖滾VIP區 (A排)", 4);
    }

    /**
     * 顯示系統主畫面與即時狀態公告列
     */
    private static void printMainMenu() {
        String accessStatus = hasTicketAccess ? "【已取得購票資格 ✅】" : "【尚未排隊進場 ⏳】";
        System.out.println("\n============================================================");
        System.out.println("      ★ 2026 WORLD TOUR 演唱會智慧搶票與劃位模擬系統 ★      ");
        System.out.println("============================================================");
        System.out.printf("【系統即時公告】前方排隊人數：%d 人 | 退票候補池：%d 張%n",
                waitingQueue.size(), refundStack.size());
        System.out.println("【目前帳號狀態】" + accessStatus);
        System.out.println("------------------------------------------------------------");
        System.out.println("  [1] 進入搶票排隊大廳 (Queue 佇列先進先出模擬)");
        System.out.println("  [2] 查詢各區票價與剩餘票數 (Map 字典即時查詢)");
        System.out.println("  [3] 立即選位與結帳劃位 (Set 集合防重複劃位驗證)");
        System.out.println("  [4] 辦理退票 / 搶購退票釋出 (Stack 堆疊後進先出候補池)");
        System.out.println("  [5] 查看我的已購票券明細 (List 清單紀錄查詢)");
        System.out.println("  [0] 離開系統");
        System.out.println("============================================================");
        System.out.print("請輸入功能代碼 [0-5] > ");
    }

    /**
     * 功能 [1]：利用 Queue（先進先出）模擬線上排隊大廳
     * 使用者每次按 Enter 可推進排隊進度，直到前方人數清空並取得購票資格
     */
    private static void handleQueueLobby(Scanner scanner) {
        System.out.println("\n---------------- 【搶票排隊大廳 (Queue 佇列模擬)】 ----------------");
        if (hasTicketAccess) {
            System.out.println(">> 您已經通過排隊驗證並取得購票資格！可直接選擇功能 [3] 進行劃位。");
            return;
        }

        while (!waitingQueue.isEmpty()) {
            System.out.println("目前排在您前方的購票者依序為：" + waitingQueue);
            System.out.printf("前方還有 %d 人，預估等待時間約 %d 秒...%n",
                    waitingQueue.size(), waitingQueue.size() * 5);
            System.out.print(">> 請按 [Enter 鍵] 推進系統放行進度（或輸入 Q 暫時返回主選單）：");
            String input = scanner.nextLine().trim();
            if (input.equalsIgnoreCase("Q")) {
                System.out.println(">> 已暫時離開排隊大廳，您的排隊進度已保留。");
                return;
            }
            // 從佇列前端移除一位已完成購票的排隊者（FIFO 先進先出）
            String finishedUser = waitingQueue.poll();
            System.out.println("   [系統放行] 「" + finishedUser + "」已完成購票離場！");
        }

        hasTicketAccess = true;
        System.out.println("\n🎉 恭喜！前方排隊人潮已消化完畢，您已正式進入購票頁面（解鎖功能 [3]）！");
    }

    /**
     * 功能 [2]：利用 Map（字典）查詢各票區票價與即時剩餘張數
     */
    private static void showZoneInfo() {
        System.out.println("\n---------------- 【各區票價與即時庫存 (Map 字典查詢)】 ----------------");
        System.out.printf("%-18s | %-10s | %-10s%n", "票區名稱", "單張票價", "即時剩餘張數");
        System.out.println("------------------------------------------------------------");
        for (String zone : zonePriceMap.keySet()) {
            int price = zonePriceMap.get(zone);
            int stock = zoneStockMap.get(zone);
            System.out.printf("%-16s | $%,8d | %6d 張%n", zone, price, stock);
        }
        System.out.println("------------------------------------------------------------");
    }

    /**
     * 功能 [3]：顯示即時座位矩陣，並利用 Set（集合）進行防重複劃位檢查
     */
    private static void handleSeatSelection(Scanner scanner) {
        System.out.println("\n---------------- 【即時座位表：[O]可選 / [X]已售】 ----------------");
        if (!hasTicketAccess) {
            System.out.println(">> [權限不足] 您尚未完成排隊！請先執行功能 [1] 進入排隊大廳取得資格。");
            return;
        }

        printSeatMap();
        System.out.print("請輸入欲購買的座位編號（例如 A2，輸入 Q 取消）：");
        String seatInput = scanner.nextLine().trim().toUpperCase();

        if (seatInput.equals("Q")) {
            return;
        }

        // 1. 檢查座位編號格式是否合法
        if (!ALL_VALID_SEATS.contains(seatInput)) {
            System.out.println(">> [無效座位] 查無「" + seatInput + "」座位，請輸入 A1~A5、B1~B5 或 C1~C5！");
            return;
        }

        // 2. 利用 Set 集合檢查該座位是否已被售出（O(1) 時間複雜度快速比對）
        if (soldSeats.contains(seatInput)) {
            System.out.println(">> [劃位失敗] 手慢一步！座位【" + seatInput + "】已被其他粉絲搶先買走囉！");
            return;
        }

        // 3. 驗證通過：將座位加入已售出集合（Set）、更新票區庫存（Map）、新增個人票夾（List）
        soldSeats.add(seatInput);
        // 若該座位原本在退票候補堆疊中，也同步移除
        refundStack.remove(seatInput);

        String zoneName = getZoneNameBySeat(seatInput);
        int price = zonePriceMap.get(zoneName);
        zoneStockMap.put(zoneName, zoneStockMap.get(zoneName) - 1);

        String ticketRecord = String.format("座位【%s】- %s ($%,d)", seatInput, zoneName.trim(), price);
        myTickets.add(ticketRecord);

        System.out.println("\n✅ [驗證通過] 恭喜成功鎖定並結帳：" + ticketRecord + "！");
    }

    /**
     * 功能 [4]：辦理退票（將座位推入 Stack 頂端）或一鍵搶購最新退票釋出（從 Stack 頂端彈出）
     */
    private static void handleRefundAndReclaim(Scanner scanner) {
        System.out.println("\n---------------- 【退票與清票候補池 (Stack 堆疊模擬)】 ----------------");
        System.out.println("目前退票候補池（Stack 堆疊，最上方為最新釋出）：" + refundStack);
        System.out.println("  [1] 我要辦理退票（將已購票券退回候補池頂端）");
        System.out.println("  [2] 一鍵搶購「最新釋出」的黃金退票（從堆疊頂端優先取出）");
        System.out.println("  [0] 返回主選單");
        System.out.print("請選擇操作 [0-2] > ");
        String subChoice = scanner.nextLine().trim();

        if (subChoice.equals("1")) {
            if (myTickets.isEmpty()) {
                System.out.println(">> 您目前沒有任何已購票券可辦理退票！");
                return;
            }
            showMyTickets();
            System.out.print("請輸入要退票的座位代號（例如 A2）：");
            String refundSeat = scanner.nextLine().trim().toUpperCase();

            // 尋找個人票夾中是否有該座位
            String targetTicket = null;
            for (String ticket : myTickets) {
                if (ticket.contains("【" + refundSeat + "】")) {
                    targetTicket = ticket;
                    break;
                }
            }

            if (targetTicket == null) {
                System.out.println(">> [退票失敗] 您的已購票夾中找不到座位【" + refundSeat + "】！");
                return;
            }

            // 執行退票：從個人清單移除、從已售出集合移除、推入退票堆疊頂端（Push）、加回庫存
            myTickets.remove(targetTicket);
            soldSeats.remove(refundSeat);
            refundStack.push(refundSeat);

            String zoneName = getZoneNameBySeat(refundSeat);
            zoneStockMap.put(zoneName, zoneStockMap.get(zoneName) + 1);

            System.out.println(">> [退票成功] 已退掉座位【" + refundSeat + "】，該票券已進入退票候補堆疊最頂端！");

        } else if (subChoice.equals("2")) {
            if (!hasTicketAccess) {
                System.out.println(">> [權限不足] 請先執行功能 [1] 完成排隊，才能搶購清票釋出票券！");
                return;
            }
            if (refundStack.isEmpty()) {
                System.out.println(">> 目前退票候補池空空如也，尚無新釋出的票券！");
                return;
            }

            // 利用 Stack 後進先出（LIFO）特性，彈出最新退出的座位（Pop）
            String hotSeat = refundStack.pop();
            soldSeats.add(hotSeat);

            String zoneName = getZoneNameBySeat(hotSeat);
            int price = zonePriceMap.get(zoneName);
            zoneStockMap.put(zoneName, zoneStockMap.get(zoneName) - 1);

            String ticketRecord = String.format("座位【%s】- %s ($%,d) [清票候補]", hotSeat, zoneName.trim(), price);
            myTickets.add(ticketRecord);

            System.out.println("🔥 [神手搶票成功] 您從候補池頂端搶到了最新釋出的：" + ticketRecord + "！");
        }
    }

    /**
     * 功能 [5]：查看使用者個人已購票券清單（List）與總金額統計
     */
    private static void showMyTickets() {
        System.out.println("\n---------------- 【我的已購票券明細 (List 清單)】 ----------------");
        if (myTickets.isEmpty()) {
            System.out.println("（目前尚無購票紀錄，快去搶票吧！）");
            return;
        }
        for (int i = 0; i < myTickets.size(); i++) {
            System.out.printf("  %d. %s%n", (i + 1), myTickets.get(i));
        }
        System.out.println("------------------------------------------------------------");
    }

    /**
     * 輔助方法：動態繪製舞台方位與各排座位狀態圖（[O]可選 / [X]已售）
     */
    private static void printSeatMap() {
        System.out.println("                    [  主 舞 台  STAGE  ]                   ");
        printRowSeats("搖滾VIP區 ($6,800)", "A");
        printRowSeats("一樓特區  ($5,200)", "B");
        printRowSeats("二樓看台區($3,800)", "C");
        System.out.println("------------------------------------------------------------");
    }

    /**
     * 輔助方法：印出單一排（1~5號）的即時可選狀態
     */
    private static void printRowSeats(String label, String rowPrefix) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("  %-18s | ", label));
        for (int i = 1; i <= 5; i++) {
            String seatId = rowPrefix + i;
            String status = soldSeats.contains(seatId) ? "[X]" : "[O]";
            sb.append(seatId).append(":").append(status).append("  ");
        }
        System.out.println(sb.toString());
    }

    /**
     * 輔助方法：根據座位代號首字母（A/B/C）對應所屬票區名稱
     */
    private static String getZoneNameBySeat(String seatId) {
        if (seatId.startsWith("A")) {
            return "搖滾VIP區 (A排)";
        } else if (seatId.startsWith("B")) {
            return "一樓特區   (B排)";
        } else {
            return "二樓看台區 (C排)";
        }
    }
}