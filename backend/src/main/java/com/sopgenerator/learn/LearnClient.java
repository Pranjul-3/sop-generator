package com.sopgenerator.learn;

import com.sopgenerator.domain.LearnSearchHit;
import java.util.List;

/** Read access to Microsoft Learn content. */
public interface LearnClient {

    List<LearnSearchHit> search(String query);

    /** Returns the full page as markdown. */
    String fetch(String url);
}
