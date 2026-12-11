package com.jeang.glserver.service;

import com.jeang.glcommon.result.PageResult;
import com.jeang.glpojo.dto.ReviewSubmitDTO;
import com.jeang.glpojo.vo.UserCreditVO;

public interface ReviewService {

    PageResult pending(Integer page, Integer pageSize);

    PageResult received(Integer page, Integer pageSize);

    void submit(ReviewSubmitDTO submitDTO);

    UserCreditVO currentCredit();

    UserCreditVO creditOf(Long userId);
}
