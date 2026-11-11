package com.xiqu.xiquplatform.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiqu.xiquplatform.entity.Comment;
import com.xiqu.xiquplatform.entity.Post;
import com.xiqu.xiquplatform.entity.User;
import com.xiqu.xiquplatform.mapper.CommentMapper;
import com.xiqu.xiquplatform.mapper.PostMapper;
import com.xiqu.xiquplatform.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 社区帖子初始数据：仅在帖子表为空时插入戏曲主题示例帖
 */
@Component
public class PostDataInitializer implements ApplicationRunner {

    @Autowired
    private PostMapper postMapper;

    @Autowired
    private CommentMapper commentMapper;

    @Autowired
    private UserMapper userMapper;

    @Override
    public void run(ApplicationArguments args) {
        Long count = postMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }

        User user = userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getStatus, 1).last("LIMIT 1")
        );
        if (user == null) {
            return;
        }

        Long userId = user.getId();
        LocalDateTime now = LocalDateTime.now();

        Post[] posts = {
            createPost(userId, "京剧《贵妃醉酒》舞台赏析", "戏曲评论",
                "梅兰芳先生的《贵妃醉酒》将旦角的身段与唱腔融为一体。百花亭中，杨玉环举杯独饮，醉态婀娜，水袖翻飞间尽显盛唐风华。「海岛冰轮初转腾」一句，把贵妃的孤寂与傲骨唱得入木三分。", now.minusDays(1)),
            createPost(userId, "昆曲《牡丹亭》水磨腔韵味", "戏曲评论",
                "昆曲被誉为「百戏之祖」，《牡丹亭》更是经典中的经典。杜丽娘「游园惊梦」一折，水磨腔婉转细腻，似行云流水。汤显祖笔下「情不知所起，一往而深」，在昆曲的唱念做打中得到了最完美的诠释。", now.minusDays(2)),
            createPost(userId, "黄梅戏《天仙配》经典唱段分享", "剧目推荐",
                "「树上的鸟儿成双对，绿水青山带笑颜」——这句唱词陪伴了几代人的成长。董永与七仙女的故事，用黄梅戏清新质朴的唱腔娓娓道来，既有民间生活的烟火气，又饱含对美好爱情的向往。", now.minusDays(3)),
            createPost(userId, "豫剧《花木兰》行当与武戏观赏", "学习交流",
                "豫剧《花木兰》中「刘大哥讲话理太偏」一段脍炙人口。花木兰女扮男装、代父从军，唱念做打兼具。豫剧唱腔高亢激昂，武戏干净利落，充分展现了中原戏曲的豪迈气概与巾帼风采。", now.minusDays(4)),
            createPost(userId, "初学戏曲：认识生旦净丑四大行当", "学习交流",
                "戏曲行当分为生、旦、净、丑。生行多为男性角色，旦行扮演女性，净行脸谱鲜明、性格豪放，丑行诙谐幽默。入门时不妨从《贵妃醉酒》《三岔口》等经典折子戏开始，逐步感受各剧种的独特魅力。", now.minusDays(5))
        };

        for (Post post : posts) {
            postMapper.insert(post);
        }

        if (posts[0].getId() != null) {
            insertComment(userId, posts[0].getId(),
                "水袖功真是京剧旦角的精髓，贵妃醉酒里的卧鱼身段也极难练。", now.minusHours(12));
            insertComment(userId, posts[0].getId(),
                "建议配合梅兰芳先生的演出录像一起看，更能体会身段之美。", now.minusHours(8));
        }
        if (posts[1].getId() != null) {
            insertComment(userId, posts[1].getId(),
                "牡丹亭的曲牌结构非常讲究，游园和惊梦两段对比尤为动人。", now.minusHours(20));
        }
    }

    private Post createPost(Long userId, String title, String category, String content, LocalDateTime createdAt) {
        Post post = new Post();
        post.setUserId(userId);
        post.setTitle(title);
        post.setCategory(category);
        post.setContent(content);
        post.setViewCount(0);
        post.setLikeCount(0);
        post.setStatus(1);
        post.setCreatedAt(createdAt);
        post.setUpdatedAt(createdAt);
        return post;
    }

    private void insertComment(Long userId, Long postId, String content, LocalDateTime createdAt) {
        Comment comment = new Comment();
        comment.setUserId(userId);
        comment.setPostId(postId);
        comment.setContent(content);
        comment.setStatus(1);
        comment.setCreatedAt(createdAt);
        comment.setUpdatedAt(createdAt);
        commentMapper.insert(comment);
    }
}
