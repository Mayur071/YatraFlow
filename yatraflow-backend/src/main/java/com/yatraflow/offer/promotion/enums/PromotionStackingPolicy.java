package com.yatraflow.offer.promotion.enums;

public enum PromotionStackingPolicy {

    /*
     * This promotion cannot be combined with
     * other discount promotions.
     */
    EXCLUSIVE,

    /*
     * This promotion can be combined with
     * other eligible promotions.
     */

    STACKABLE
}
