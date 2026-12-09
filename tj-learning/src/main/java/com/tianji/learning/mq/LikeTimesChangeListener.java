package com.tianji.learning.mq;

import com.tianji.api.dto.remark.LikeRecordFormDTO;
import com.tianji.api.dto.remark.LikeTimesDTO;
import com.tianji.common.autoconfigure.mq.MessageEnvelope;
import com.tianji.learning.domain.po.InteractionReply;
import com.tianji.learning.domain.po.Note;
import com.tianji.learning.service.IInteractionReplyService;
import com.tianji.learning.service.INoteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import static com.tianji.common.constants.MqConstants.Exchange.LIKE_RECORD_EXCHANGE;
import static com.tianji.common.constants.MqConstants.Key.NOTE_LIKED_TIMES_KEY;
import static com.tianji.common.constants.MqConstants.Key.QA_LIKED_TIMES_KEY;

@Slf4j
@Component
@RequiredArgsConstructor
public class LikeTimesChangeListener {

    private final IInteractionReplyService replyService;

    private final INoteService  noteService;
    @RabbitListener(bindings = @QueueBinding(
           value = @Queue(name = "qa.like.times.queue",durable = "true"),
           exchange = @Exchange(name = LIKE_RECORD_EXCHANGE, type = ExchangeTypes.TOPIC),
           key = QA_LIKED_TIMES_KEY
    ))
    public void listenReplyLikedTimesChange(MessageEnvelope<List<LikeTimesDTO>> envelope){
          List<LikeTimesDTO> likeTimesDTOS = envelope.getData();
          log.debug("监听到回答或评论的点赞数变更的消息，msgId：{}", envelope.getMsgId());
          List<InteractionReply> list = new ArrayList<>(likeTimesDTOS.size());
        for (LikeTimesDTO likeTimesDTO : likeTimesDTOS) {
            InteractionReply reply = new InteractionReply();
            reply.setId(likeTimesDTO.getBizId());
            reply.setLikedTimes(likeTimesDTO.getLikeTimes());
            list.add(reply);
        }
        replyService.updateBatchById(list);
    }


    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "note.like.times.queue",durable = "true"),
            exchange = @Exchange(name =LIKE_RECORD_EXCHANGE,type = ExchangeTypes.TOPIC),
            key = NOTE_LIKED_TIMES_KEY
    ))
    public void listenNoteLikedTimesChange(MessageEnvelope<List<LikeTimesDTO>> envelope){
        List<LikeTimesDTO> dtos = envelope.getData();
        log.debug("监听到笔记的点赞数发生变更的消息，msgId：{}", envelope.getMsgId());
        List<Note>  list = new ArrayList<>(dtos.size());
        //查询点赞数变化的笔记
        for (LikeTimesDTO dto : dtos) {
            Note note = new Note();
            note.setId(dto.getBizId());
            note.setLikedTimes(dto.getLikeTimes());
            list.add(note);
        }
        noteService.updateBatchById(list);
    }
}