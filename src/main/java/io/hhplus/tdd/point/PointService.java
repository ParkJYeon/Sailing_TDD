package io.hhplus.tdd.point;

import io.hhplus.tdd.database.PointHistoryTable;
import io.hhplus.tdd.database.UserPointTable;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PointService {

    private final PointHistoryTable pointHistoryTable;
    private final UserPointTable userPointTable;


    public UserPoint getUserPointById(long id){

        return userPointTable.selectById(id);
    }

    public List<PointHistory> getPointHistoryById(long id){
        return pointHistoryTable.selectAllByUserId(id);
    }

    public UserPoint chargeUserPointById(long id, long amount) {
        UserPoint existPoint = userPointTable.selectById(id);
        long modifiedPoint = existPoint.point() + amount;
        pointHistoryTable.insert(id, amount, TransactionType.CHARGE, System.currentTimeMillis());

        return userPointTable.insertOrUpdate(id, modifiedPoint);
    }

    public UserPoint useUserPointById(long id, long amount){
        UserPoint existPoint = userPointTable.selectById(id);
        if(checkPossibleToUseUserPoint(existPoint.point(), amount)){
            long modifiedPoint = existPoint.point() - amount;
            pointHistoryTable.insert(id, amount, TransactionType.USE, System.currentTimeMillis());
            return userPointTable.insertOrUpdate(id, modifiedPoint);
        }else{
            return new UserPoint(id, existPoint.point(), existPoint.updateMillis());
        }
    }

    public boolean checkPossibleToUseUserPoint(long amount, long use){
        return amount >= use;
    }


}
