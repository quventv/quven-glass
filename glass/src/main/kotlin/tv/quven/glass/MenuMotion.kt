package tv.quven.glass

import androidx.compose.ui.unit.dp

/**
 * Represents how a menu leaves what it opens from and goes back into it.
 *
 * @property opening How it opens.
 * @property closing How it closes.
 */
internal class MenuMotion(val opening: MorphScore, val closing: MorphScore) {

    companion object {
        /** Gets the motion of a menu a whole control turns into. */
        val OfControl: MenuMotion = MenuMotion(MorphScore.MenuOpening, MorphScore.MenuClosing)

        /**
         * Gets the motion of a menu that leaves one button of a group. The group keeps the size of its press a while longer, then lets a drop
         * down on a neck that holds to it until the menu has nearly its size, and is whole again long before the drop has gone back.
         */
        val OfGroup: MenuMotion = MenuMotion(
            opening = MorphScore(
                begins = 12,
                leaves = 64,
                poses = arrayOf(
                    0 to MorphPose.Closed.copy(swell = 8.dp),
                    12 to MorphPose.Closed.copy(swell = 8.dp),
                    61 to MorphPose.Closed.copy(swell = 4.dp, face = 0.9f),
                    77 to MorphPose(0.1f, 0.25f, 0.1f, 0.13f, 1f, glass = 0.7f, tone = 0.45f, dull = 0.3f, face = 0.6f, disc = 0.55f, join = 80.dp, bare = 0.6f, yields = 0.5f),
                    94 to MorphPose(0.245f, 0.535f, 0.22f, 0.29f, 1f, tone = 0.55f, dull = 0.3f, face = 0.15f, disc = 0.3f, join = 100.dp, bare = 0.7f, yields = 0.5f),
                    111 to MorphPose(0.38f, 0.76f, 0.32f, 0.42f, 1f, tone = 0.55f, dull = 0.35f, disc = 0.2f, past = -3.dp, join = 120.dp, bare = 0.7f, yields = 0.5f),
                    127 to MorphPose(0.51f, 0.96f, 0.43f, 0.54f, 1f, tone = 0.57f, dull = 0.45f, disc = 0.12f, past = -6.dp, join = 120.dp, bare = 0.65f, yields = 0.5f),
                    144 to MorphPose(0.63f, 1.15f, 0.57f, 0.67f, 1f, tone = 0.62f, dull = 0.6f, content = 0.17f, zoom = 1.55f, rides = 0.30f, disc = 0.07f, past = -8.dp, join = 120.dp, bare = 0.5f, yields = 0.55f, warp = 45.dp),
                    161 to MorphPose(0.736f, 1.3f, 0.69f, 0.78f, 1f, tone = 0.7f, dull = 0.72f, content = 0.4f, zoom = 1.49f, rides = 0.30f, disc = 0.03f, past = -10.dp, join = 120.dp, bare = 0.35f, yields = 0.6f, warp = 42.dp),
                    186 to MorphPose(0.84f, 1.38f, 0.8f, 0.88f, 1f, tone = 0.8f, dull = 0.85f, content = 0.65f, zoom = 1.378f, rides = 0.18f, bare = 0.17f, yields = 0.75f, warp = 35.dp),
                    211 to MorphPose(0.92f, 1.41f, 0.89f, 0.96f, 1f, tone = 0.88f, dull = 0.94f, content = 0.79f, zoom = 1.265f, rides = 0.08f, bare = 0.07f, yields = 0.85f, warp = 27.dp),
                    245 to MorphPose(1f, 1.28f, 0.99f, 1f, 0.9f, content = 0.88f, zoom = 1.138f, rides = 0.02f, warp = 15.dp),
                    262 to MorphPose(1.015f, 1.21f, 1.015f, 1.015f, 0.78f, content = 0.92f, zoom = 1.098f, warp = 10.dp),
                    278 to MorphPose(1.02f, 1.16f, 1.03f, 1.03f, 0.65f, content = 0.96f, zoom = 1.064f, warp = 6.dp),
                    319 to MorphPose(1.03f, 1.08f, 1.035f, 1.036f, 0.4f, content = 0.99f, zoom = 1.02f, warp = 1.5.dp),
                    352 to MorphPose(1.026f, 1.03f, 1.029f, 1.031f, 0.2f, content = 0.995f, zoom = 1.01f),
                    402 to MorphPose(1.01f, 1.005f, 1.01f, 1.01f, 0.06f, content = 1f, zoom = 1.002f),
                    469 to MorphPose.Open,
                ),
            ),
            closing = MorphScore(
                leaves = 60,
                poses = arrayOf(
                    0 to MorphPose.Open,
                    34 to MorphPose(1f, 1.11f, 1f, 1f, 0.08f, tone = 0.85f, dull = 0.9f, content = 0.95f, zoom = 1.038f, bare = 0.25f, yields = 0.6f),
                    51 to MorphPose(0.96f, 1.3f, 0.94f, 0.98f, 0.2f, tone = 0.7f, dull = 0.7f, content = 0.75f, zoom = 1.131f, bare = 0.5f, yields = 0.3f),
                    67 to MorphPose(0.89f, 1.44f, 0.86f, 0.94f, 0.35f, tone = 0.58f, dull = 0.5f, content = 0.42f, zoom = 1.279f, bare = 0.6f, yields = 0.15f),
                    84 to MorphPose(0.8f, 1.39f, 0.77f, 0.87f, 0.48f, tone = 0.52f, dull = 0.45f, content = 0.18f, zoom = 1.46f, disc = 0.03f, join = 90.dp, bare = 0.65f, yields = 0.15f),
                    100 to MorphPose(0.7f, 1.3f, 0.67f, 0.78f, 0.58f, tone = 0.5f, dull = 0.4f, disc = 0.08f, join = 120.dp, bare = 0.65f, yields = 0.15f),
                    125 to MorphPose(0.58f, 1.12f, 0.53f, 0.62f, 0.75f, tone = 0.46f, dull = 0.3f, face = 0.03f, disc = 0.17f, past = 2.dp, join = 120.dp, bare = 0.62f, yields = 0.15f),
                    150 to MorphPose(0.47f, 0.94f, 0.38f, 0.46f, 0.9f, tone = 0.42f, dull = 0.2f, face = 0.08f, disc = 0.3f, past = 5.dp, join = 120.dp, bare = 0.6f, yields = 0.12f),
                    175 to MorphPose(0.35f, 0.7f, 0.24f, 0.26f, 1f, tone = 0.36f, dull = 0.12f, face = 0.25f, disc = 0.45f, past = 10.dp, join = 110.dp, bare = 0.6f, yields = 0.1f),
                    195 to MorphPose(0.245f, 0.48f, 0.13f, 0.1f, 1f, tone = 0.28f, dull = 0.05f, face = 0.45f, disc = 0.62f, past = 14.dp, join = 100.dp, bare = 0.6f, yields = 0.05f),
                    225 to MorphPose(0.19f, 0.34f, 0.05f, 0.02f, 1f, glass = 0.95f, tone = 0.18f, dull = 0f, face = 0.7f, disc = 0.72f, past = 12.dp, join = 90.dp, bare = 0.6f, yields = 0f),
                    250 to MorphPose(0.15f, 0.24f, 0f, -0.04f, 1f, glass = 0.85f, tone = 0.1f, dull = 0f, face = 0.85f, disc = 0.8f, past = 10.dp, join = 80.dp, bare = 0.6f, yields = 0f),
                    286 to MorphPose(0.1f, 0.1f, -0.08f, -0.1f, 1f, glass = 0.5f, tone = 0.05f, dull = 0f, face = 0.95f, disc = 0.92f, past = 6.dp, join = 70.dp, bare = 0.6f, yields = 0f),
                    326 to MorphPose(0.05f, 0f, -0.15f, -0.15f, 1f, glass = 0f, tone = 0f, dull = 0f, face = 0.98f, disc = 1f, past = 3.dp, yields = 0f),
                    416 to MorphPose.Closed,
                ),
            ),
        )
    }
}
