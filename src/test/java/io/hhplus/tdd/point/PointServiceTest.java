package io.hhplus.tdd.point;

import io.hhplus.tdd.database.PointHistoryTable;
import io.hhplus.tdd.database.UserPointTable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PointServiceTest {

    /**
     * 단위 테스트 사항 및 작성 이유
     * 1. 정상 데이터 (UserPoint) 조회 검증
     * 2. 존재하지 않는 id에 대한 UserPoint 조회 검증
     * ----> userPoint 조회 시, 각 케이스 (table에 존재, 존재X)에 대한 동작 확인이 필요
     *
     * 3. 기존 사용자 (포인트 존재)의 포인트 충전 검증
     * 4. 신규 사용자 (포인트 X)의 포인트 충전 검증
     * ----> userPoint 충전 시, 기존에 존재하는 데이터와 새로 처음부터 충전하는 케이스 각각에 대해
     *          정상적으로 데이터가 저장/수정되는 지에 대한 동작 확인이 필요
     *          데이터 조회 -> 데이터 삽입의 절차가 제대로 이루어지는 지 확인
     *          추가적으로 충전의 경우 history에도 추가 동작이 이루어지는 지에 대한 확인이 필요하여
     *          신규 충전 케이스에 대해 추자적으로 pointHistoryTable 저장 동작까지 확인.
     *
     * 5. 정상 데이터 (PointHistory) 조회 검증
     * 6. 존재하지 않는 id에 대한 PointHistory 조회 검증
     * ----> pointHistory 조회 시, 각 케이스 (table에 존재, 존재X)에 대한 동작 확인이 필요
     *
     * 7. 기존 사용자 포인트 양보다 적게 사용할 떄의 동작 검증
     * 8. 보유하고 있는 포인트 양보다 많게 사용할 때 실패 동작 검증
     * ----> userPoint 사용 시, 정상케이스 (기존 포인트 >= 사용할 포인트)에서는 데이터가 수정되는지,
     *          비정상케이스 (기존포인트 < 사용할 포인트)에서는 데이터 수정이 이루어지지 않는지에 대한 동작 확인이 필요
     *          UserPoint 데이터 조회는 모두 이루어져야하나
     *          정상 케이스에 대해서는 userPointTable, pointHistoryTable에서의 insert 동작이 모두 이루어져야하며
     *          비정상 케이스에 대해서는 두 insert 동작 모두 호출되지 않아야함
     */


    @Test
    @DisplayName("존재하는 id에 대한 userPoint 조회 시 유효한 데이터가 반환된다.")
    void verify_select_UserPoint_By_ExistingId() {

        UserPointTable userPointTable = mock(UserPointTable.class);
        PointHistoryTable pointHistoryTable = mock(PointHistoryTable.class);
        PointService service = new PointService(pointHistoryTable, userPointTable);

        long userId = 1L;
        long expectedPoint = 100L;

        UserPoint expectedUserPoint = new UserPoint(userId, expectedPoint, System.currentTimeMillis());

        when(userPointTable.selectById(userId)).thenReturn(expectedUserPoint);

        UserPoint actualUserPoint = service.getUserPointById(userId);

        assertEquals(expectedUserPoint.id(), actualUserPoint.id());
        assertEquals(expectedUserPoint.point(), actualUserPoint.point());
    }

    @Test
    @DisplayName("존재하지 않는 id에 대한 userPoint 조회 시 무효한 데이터가 반환된다.")
    void verify_select_UserPoint_By_Empty_Id() {

        UserPointTable userPointTable = mock(UserPointTable.class);
        PointHistoryTable pointHistoryTable = mock(PointHistoryTable.class);
        PointService service = new PointService(pointHistoryTable, userPointTable);


        long id = 100L;


        UserPoint expectedUserPoint = UserPoint.empty(id);
        when(userPointTable.selectById(id)).thenReturn(expectedUserPoint);

        UserPoint userPoint = service.getUserPointById(id);
        assertEquals(expectedUserPoint.id(), userPoint.id());
        assertEquals(expectedUserPoint.point(), userPoint.point());
    }


    @Test
    @DisplayName("신규 사용자 포인트 충전 시 충전된 금액은 충전금액만큼만 존재한다. history에도 데이터가 하나 추가된다.")
    void verify_charge_new_User() {

        UserPointTable userPointTable = mock(UserPointTable.class);
        PointHistoryTable pointHistoryTable = mock(PointHistoryTable.class);
        PointService service = new PointService(pointHistoryTable, userPointTable);


        long id = 1L;
        long amount = 100L;



        UserPoint expectedUserPoint = new UserPoint(id, amount, System.currentTimeMillis());
        PointHistory expectedHistory = new PointHistory(1L, id, amount, TransactionType.CHARGE, System.currentTimeMillis());

        when(userPointTable.selectById(id)).thenReturn(UserPoint.empty(id));
        when(userPointTable.insertOrUpdate(id, amount)).thenReturn(expectedUserPoint);
        when(pointHistoryTable.insert(eq(id), eq(amount), eq(TransactionType.CHARGE), anyLong())).thenReturn(expectedHistory);
        UserPoint userPoint = service.chargeUserPointById(id, amount);

        assertEquals(expectedUserPoint.point(), userPoint.point());
        verify(pointHistoryTable, times(1)).insert(eq(id), eq(amount), eq(TransactionType.CHARGE), anyLong());

    }

    @Test
    @DisplayName("기존 사용자 포인트 충전 시 충전된 금액은 충전금액+잔액만큼만 존재한다.")
    void verify_charge_existUser() {
        UserPointTable userPointTable = mock(UserPointTable.class);
        PointHistoryTable pointHistoryTable = mock(PointHistoryTable.class);
        PointService service = new PointService(pointHistoryTable, userPointTable);

        long id = 1;
        long initialAmount = 100L;
        long chargeAmount = 100L;
        long expectedPoint = initialAmount + chargeAmount;


        UserPoint existingUserPoint = new UserPoint(id, initialAmount, System.currentTimeMillis());
        when(userPointTable.selectById(id)).thenReturn(existingUserPoint);

        UserPoint updatedUserPoint = new UserPoint(id, expectedPoint, System.currentTimeMillis());
        when(userPointTable.insertOrUpdate(id, expectedPoint)).thenReturn(updatedUserPoint);

        UserPoint result = service.chargeUserPointById(id, chargeAmount);

        assertEquals(expectedPoint, result.point());
        verify(userPointTable).selectById(id);
        verify(userPointTable).insertOrUpdate(id, expectedPoint);
    }

    @Test
    @DisplayName("사용 내역이 있는 user의 id로 내역을 조회하면 유효한 PointHistory 리스트가 조회된다.")
    void verify_select_UserPointHistory_By_ExistingId() {
        UserPointTable userPointTable = mock(UserPointTable.class);
        PointHistoryTable pointHistoryTable = mock(PointHistoryTable.class);
        PointService service = new PointService(pointHistoryTable, userPointTable);

        long userId = 1L;

        List<PointHistory> expectedHistory = List.of(
                new PointHistory(1L, userId, 100, TransactionType.CHARGE, System.currentTimeMillis()));

        when(pointHistoryTable.selectAllByUserId(userId)).thenReturn(expectedHistory);

        List<PointHistory> historyList = service.getPointHistoryById(userId);

        assertEquals(expectedHistory.size(), historyList.size());
        assertEquals(expectedHistory.get(0).userId(), historyList.get(0).userId());
        assertEquals(expectedHistory.get(0).amount(), historyList.get(0).amount());
    }

    @Test
    @DisplayName("사용 내역이 없는 user의 id로 내역을 조회하면 빈 PointHistory 리스트가 조회된다.")
    void verify_select_UserPointHistory_By_NotExistingId() {
        UserPointTable userPointTable = mock(UserPointTable.class);
        PointHistoryTable pointHistoryTable = mock(PointHistoryTable.class);
        PointService service = new PointService(pointHistoryTable, userPointTable);

        long userId = 1L;

        when(pointHistoryTable.selectAllByUserId(userId)).thenReturn(new ArrayList<>());

        List<PointHistory> historyList = service.getPointHistoryById(userId);

        assertThat(historyList).isEmpty();
    }

    @Test
    @DisplayName("정상적인 포인트 사용의 경우 포인트 차감이 정상적으로 이루어진다")
    void verify_usePoint_Normal() {
        UserPointTable userPointTable = mock(UserPointTable.class);
        PointHistoryTable pointHistoryTable = mock(PointHistoryTable.class);
        PointService service = new PointService(pointHistoryTable, userPointTable);

        long userId = 1L;
        long amount = 100L;
        long usePoint = 50L;
        long expectedPoint = amount - usePoint;

        when(userPointTable.selectById(userId)).thenReturn(new UserPoint(userId, amount, System.currentTimeMillis()));
        boolean isPossibleToUsePoint = service.checkPossibleToUseUserPoint(amount, usePoint);
        assertThat(isPossibleToUsePoint).isTrue();

        when(userPointTable.insertOrUpdate(userId, amount-usePoint)).thenReturn(new UserPoint(userId, amount-usePoint, System.currentTimeMillis()));
        UserPoint result = service.useUserPointById(userId, usePoint);
        assertEquals(expectedPoint, result.point());
        verify(pointHistoryTable, times(1)).insert(eq(userId), eq(amount-usePoint), eq(TransactionType.USE), anyLong());
    }


    @Test
    @DisplayName("보유하고 있는 포인트의 양보다 더 많이 사용할 경우 포인트 차감이 정상적으로 이루어지지 않는다")
    void verify_usePoint_Abnormal() {
        UserPointTable userPointTable = mock(UserPointTable.class);
        PointHistoryTable pointHistoryTable = mock(PointHistoryTable.class);
        PointService service = new PointService(pointHistoryTable, userPointTable);

        long userId = 1L;
        long amount = 0L;
        long usePoint = 100L;

        when(userPointTable.selectById(userId)).thenReturn(new UserPoint(userId, amount, System.currentTimeMillis()));
        boolean isPossibleToUsePoint = service.checkPossibleToUseUserPoint(amount, usePoint);
        assertThat(isPossibleToUsePoint).isFalse();

        UserPoint result = service.useUserPointById(userId, usePoint);

        verify(userPointTable, times(0)).insertOrUpdate(userId, amount-usePoint);
        verify(pointHistoryTable, times(0)).insert(eq(userId), eq(amount), eq(TransactionType.USE), anyLong());
        assertEquals(amount, result.point());
    }


}