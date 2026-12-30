package com.kinetic.earstails.physics.server;

import com.kinetic.earstails.capability.PlayerEarsTailData;
import com.kinetic.earstails.physics.core.PhysicsChain;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Pose;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-side replica of alpha5 tail solver; client rendering remains unchanged. */
public final class ServerTailPhysics {
    public static final int MAX_USER_SEGMENTS = 6;
    public static final int MAX_PHYSICAL_SEGMENTS = 18;
    public static final int MAX_TAILS = 9;
    private final Map<UUID, PlayerPhysicsData> playerData = new HashMap<>();
    public static class EarHitbox { public double worldX, worldY, worldZ, radius; public boolean collided; }
    public static class TailChainInstance {
        public final PhysicsChain chain = new PhysicsChain();
        /** Frame-local rendering value, set from interpolated per-player wetness. */
        public float renderWetness, renderPartial;
        public long renderTick;
        public Vec3[] points = new Vec3[MAX_PHYSICAL_SEGMENTS];
        public Vec3[] prevPoints = new Vec3[MAX_PHYSICAL_SEGMENTS];
        public Vec3[] smoothPoints = new Vec3[MAX_PHYSICAL_SEGMENTS];
        public double[] worldX = new double[MAX_PHYSICAL_SEGMENTS];
        public double[] worldY = new double[MAX_PHYSICAL_SEGMENTS];
        public double[] worldZ = new double[MAX_PHYSICAL_SEGMENTS];
        public double[] worldRadius = new double[MAX_PHYSICAL_SEGMENTS];
        public boolean[] isGround = new boolean[MAX_PHYSICAL_SEGMENTS];
    }

    public static class PlayerPhysicsData {
        /** Local cosmetic wetness; never sent to the server. */
        public float wetness, prevWetness, smoothWetness;
        boolean nearHeat;
        public final TailChainInstance[] tails = new TailChainInstance[MAX_TAILS];
        public final EarHitbox[][] earHitboxes = new EarHitbox[2][3];

        public Vec3 root = Vec3.ZERO, prevRoot = Vec3.ZERO, smoothRoot = Vec3.ZERO;
        public Vec3 prevPlayerPos = Vec3.ZERO;

        public float earSoundYaw, prevEarSoundYaw, smoothEarSoundYaw;
        private float earSoundTarget;
        private int earSoundHold;

        public float leftEarPitch, prevLeftEarPitch, smoothLeftEarPitch;
        public float leftEarRoll, prevLeftEarRoll, smoothLeftEarRoll;
        private float velLeftEarPitch = 0.0f, velLeftEarRoll = 0.0f;

        public float rightEarPitch, prevRightEarPitch, smoothRightEarPitch;
        public float rightEarRoll, prevRightEarRoll, smoothRightEarRoll;
        private float velRightEarPitch = 0.0f, velRightEarRoll = 0.0f;

        // ★ ФИЗИКА ФИГУРЫ (Отдельная физика для каждого полушария груди, попы и мешочка):
        public float chestLeftJiggleY, prevChestLeftJiggleY, smoothChestLeftJiggleY;
        public float chestLeftJiggleZ, prevChestLeftJiggleZ, smoothChestLeftJiggleZ;
        private float velChestLeftY = 0.0f, velChestLeftZ = 0.0f;

        public float chestRightJiggleY, prevChestRightJiggleY, smoothChestRightJiggleY;
        public float chestRightJiggleZ, prevChestRightJiggleZ, smoothChestRightJiggleZ;
        private float velChestRightY = 0.0f, velChestRightZ = 0.0f;

        public float hipsLeftJiggleY, prevHipsLeftJiggleY, smoothHipsLeftJiggleY;
        public float hipsLeftJiggleZ, prevHipsLeftJiggleZ, smoothHipsLeftJiggleZ;
        private float velHipsLeftY = 0.0f, velHipsLeftZ = 0.0f;

        public float hipsRightJiggleY, prevHipsRightJiggleY, smoothHipsRightJiggleY;
        public float hipsRightJiggleZ, prevHipsRightJiggleZ, smoothHipsRightJiggleZ;
        private float velHipsRightY = 0.0f, velHipsRightZ = 0.0f;

        public float pouchJiggleY, prevPouchJiggleY, smoothPouchJiggleY;
        public float pouchJiggleZ, prevPouchJiggleZ, smoothPouchJiggleZ;
        private float velPouchY = 0.0f, velPouchZ = 0.0f;

        public float prevBodyRot = 0.0f;
        public float prevHeadRot = 0.0f;
        public boolean initialized = false;
        public int activeSegments = 12;
        public int activeTails = 1;
        public long contactTick = Long.MIN_VALUE;
        // ★ 1.3.0: поза сидя/сна — хвост обвивается вокруг ног (реалистичный режим):
        public boolean sitting = false;
        public double sitBlend = 0.0D;

        // ★ 1.3.2 КОНТЕКСТНАЯ ПОЗА (кошка/лиса): несение хвоста зависит от состояния игрока.
        public double carryAngle = -1.05D;   // угол выноса от горизонтали (рад; вниз < 0)
        public double tipCurl = 0.35D;       // подкрутка кончика к пятке в покое
        public double tension = 0.30D;       // мышечный тонус: 0=вяло висит, 1=несётся прямо
        public double moveBlend = 0.0D;      // 0..1 идёт/бежит
        public double sneakBlend = 0.0D;     // 0..1 крадётся
        public double gaitPhase = 0.0D;      // фаза шага (набегает пройденной дистанцией)
        public double turnLash = 0.0D;       // «руль»: хлыст хвоста против поворота
        public double scareBlend = 0.0D;      // испуг (урон) → распушение + хлёст
        /** Мышечно поддерживаемое раскрытие фантастического веера (1 = настройка GUI). */
        public double fanSpreadScale = 1.0D;

        public PlayerPhysicsData() {
            for (int i = 0; i < MAX_TAILS; i++) {
                tails[i] = new TailChainInstance();
            }
            for (int ear = 0; ear < 2; ear++) {
                for (int s = 0; s < 3; s++) {
                    earHitboxes[ear][s] = new EarHitbox();
                }
            }
        }

        public TailChainInstance getMain() { return tails[0]; }
    }

    private static boolean bounded(float v, float max) { return Float.isFinite(v) && Math.abs(v) <= max; }
    private static boolean valid(PlayerEarsTailData d) {
        return bounded(d.getTailOffsetX(),64) && bounded(d.getTailOffsetY(),64) && bounded(d.getTailOffsetZ(),64)
            && bounded(d.getTailRotX(),90) && bounded(d.getTailFanSpread(),720)
            && bounded(d.getTailScaleX(),8) && bounded(d.getTailTaper(),8)
            && bounded(d.getTailSegmentLength(),100) && bounded(d.getTailWagAmplitude(),180)
            && bounded(d.getTailWagSpeed(),20);
    }
    public PlayerPhysicsData get(UUID id) { return playerData.get(id); }
    public void remove(UUID id) { playerData.remove(id); }
    public PlayerPhysicsData tick(Player player, PlayerEarsTailData data) {
        if (player == null || !player.isAlive() || !data.isShowTail() || !valid(data)) { if (player != null) remove(player.getUUID()); return null; }
        PlayerPhysicsData state = playerData.computeIfAbsent(player.getUUID(), k -> new PlayerPhysicsData());
        state.contactTick = player.level().getGameTime();
        state.prevRoot = state.root;
            // ★ 1.3.0: детект позы сидя/сна (стулья из мебели, спальники, /sit — ставят Pose.SITTING).
            // Плавный бленд, чтобы хвост «закручивался» и «раскручивался» мягко, а не телепортом:
            state.sitting = player.isSleeping() || player.getPose() == Pose.SITTING;
            state.sitBlend += ((state.sitting ? 1.0D : 0.0D) - state.sitBlend) * 0.10D;
            if (state.sitBlend < 0.005D) state.sitBlend = 0.0D;
            if (state.sitBlend > 0.995D) state.sitBlend = 1.0D;

            Vec3 playerPos = player.position();
            Vec3 root = applyTailOffset(computeTailRoot(player, data), player, data.getTailOffsetX(), data.getTailOffsetY(), data.getTailOffsetZ());
            Vec3 rootVelocity = root.subtract(state.prevRoot);

            boolean teleported = rootVelocity.lengthSqr() > 100.0D;
            if (teleported) {
                state.prevRoot = root;
                state.prevPlayerPos = playerPos;
                rootVelocity = Vec3.ZERO;
            }

            // ★ 1.3.2 КОНТЕКСТНАЯ ПОЗА «КОШКА/ЛИСА» (по статьям о реальном поведении):
            //  - покой: хвост СВИСАЕТ ВНИЗ, кончик подкручен к пятке (у стоящей лисы достаёт до земли);
            //  - рысь: опущен и вытянут назад, покачивается в такт шагам;
            //  - спринт/галоп: почти прямой вымпел позади — противовес;
            //  - прыжок/полёт: вытянут назад стабилизатором;
            //  - охота (крадучись): прижат к земле, кончик волочится;
            //  - урон: испуг — распушение (шерсть дыбом) и хлёст из стороны в сторону.
            Vec3 stepMove = playerPos.subtract(state.prevPlayerPos);
            double hSpeed = Math.sqrt(stepMove.x * stepMove.x + stepMove.z * stepMove.z);
            boolean sneaking = player.isShiftKeyDown() || player.isCrouching();
            // ★ 1.3.5 ЗВЕРОЛЮД-ГИБРИД (выбор владельца): лёгкое приседание (Shift) —
            // контрбаланс капуцина (хвост назад-вверх против наклона вперёд, Massaro 2016);
            // глубокая крадучись (ползание, Pose.SWIMMING на земле) — кошачий stalking:
            boolean swimming = player.isInWaterOrBubble();
            boolean crawling = player.getPose() == Pose.SWIMMING && !swimming;
            boolean airborne = !player.onGround() && !swimming;
            boolean sprinting = (player.isSprinting() && hSpeed > 0.15D) || hSpeed > 0.27D;
            boolean walking = hSpeed > 0.045D;
            boolean raining = player.level().isRainingAt(player.blockPosition());

            // Длинному хвосту требуется больший поддерживающий момент: пять длинных
            // пользовательских секций не должны вести себя как та же мышца на коротком хвосте.
            int requestedSegments = Math.max(1, Math.min(MAX_USER_SEGMENTS, data.getTailSegments()));
            double requestedBaseLength = Mth.clamp(data.getTailSegmentLength() / 16.0D * 1.22D, 0.28D, 0.66D);
            double totalTailLength = requestedSegments * requestedBaseLength;
            double lengthSupport = Mth.clamp((totalTailLength - 1.35D) / 1.75D, 0.0D, 1.0D);

            double carryTarget, curlTarget, tensionTarget;
            if (state.sitting) {
                carryTarget = -1.20D; curlTarget = 0.20D; tensionTarget = 0.50D;
            } else if (swimming) {
                // В воде хвост вытягивается вдоль тела; отдельное водное демпфирование будет
                // добавлено в solver позднее, здесь задаётся только мышечное намерение.
                carryTarget = -0.28D; curlTarget = 0.02D; tensionTarget = 0.58D;
            } else if (crawling) {
                carryTarget = -1.05D; curlTarget = 0.12D; tensionTarget = 0.20D;
            } else if (airborne) {
                carryTarget = -0.50D; curlTarget = 0.05D; tensionTarget = 0.72D;
            } else if (sneaking) {
                // Лёгкое приседание: капуцин-контрбаланс — хвост чуть назад-вверх против наклона:
                carryTarget = -0.45D; curlTarget = 0.05D; tensionTarget = 0.40D;
            } else if (sprinting) {
                carryTarget = -0.08D; curlTarget = 0.00D; tensionTarget = 0.85D;
            } else if (walking) {
                carryTarget = -0.38D + 0.12D * lengthSupport;
                curlTarget = 0.08D; tensionTarget = 0.44D + 0.14D * lengthSupport;
            } else {
                // В покое касается преимущественно кончик. Чем хвост длиннее, тем сильнее
                // мышцы основания несут его назад, вместо укладки половины длины на землю.
                carryTarget = -0.62D + 0.35D * lengthSupport;
                curlTarget = 0.18D; tensionTarget = 0.42D + 0.28D * lengthSupport;
                if (raining) {
                    // Мокрый мех спокойнее и чуть ниже, но дождь не запускает отдельное махание.
                    carryTarget -= 0.08D;
                    tensionTarget += 0.04D;
                }
            }
            state.carryAngle += (carryTarget - state.carryAngle) * 0.075D;
            state.tipCurl += (curlTarget - state.tipCurl) * 0.09D;
            state.tension += (tensionTarget - state.tension) * 0.10D;
            state.moveBlend += ((walking || sprinting ? 1.0D : 0.0D) - state.moveBlend) * 0.12D;
            // ★ 1.3.5: sneakBlend = «ползание/stalking» — прижим к земле только при нём:
            state.sneakBlend += ((crawling ? 1.0D : 0.0D) - state.sneakBlend) * 0.15D;
            state.gaitPhase += hSpeed * 6.3D; // фаза шага дистанцией: в покое хвост не качается
            double turnRate = Mth.wrapDegrees(player.yBodyRot - state.prevBodyRot);
            // Поворот — плавный противовес, не однотиковый хлыст. Прежний предел 0.022
            // давал заметный скачок ускорения всей дистальной части.
            double lashTarget = Mth.clamp(turnRate * Mth.clamp(hSpeed / 0.22D, 0.0D, 1.0D) * 0.035D, -0.008D, 0.008D);
            state.turnLash += (lashTarget - state.turnLash) * 0.16D;
            if (player.hurtTime > 0) {
                state.scareBlend += (1.0D - state.scareBlend) * 0.35D;
            } else {
                state.scareBlend *= 0.97D;
                if (state.scareBlend < 0.01D) state.scareBlend = 0.0D;
            }

            // Фантастическая многовостость: это проектное допущение, не биологический факт.
            // Мышечный root каждого хвоста удерживает свой локальный yaw, а поза плавно
            // сужает или раскрывает желаемый веер.
            double fanTarget;
            if (state.scareBlend > 0.20D) fanTarget = 1.18D;
            else if (sprinting) fanTarget = 0.58D;
            else if (swimming) fanTarget = 0.50D;
            else if (crawling) fanTarget = 0.62D;
            else if (sneaking) fanTarget = 0.78D;
            else if (state.sitting) fanTarget = 0.86D;
            else if (walking) fanTarget = 0.90D;
            else fanTarget = 1.0D;
            state.fanSpreadScale += (fanTarget - state.fanSpreadScale) * 0.08D;

            int userSegments = requestedSegments;
            int activePhysicalSegments = userSegments * 3;
            double baseLength = Mth.clamp(data.getTailSegmentLength() / 16.0D * 1.22D, 0.28D, 0.66D);
            double segmentLength = baseLength / 3.0D;
            double baseRadius = Mth.clamp(0.25D * data.getTailScaleX(), 0.14D, 0.38D);
            state.activeSegments = activePhysicalSegments;

            int tailCount = data.getTailCount();
            boolean superVolumetric = (tailCount == 10);
            int activeTails = superVolumetric ? 1 : Math.max(1, Math.min(MAX_TAILS, tailCount));
            state.activeTails = activeTails;

            // 1.4.0: 0=Классика, 1=Реалистичная скелетно-мышечная.
            int physicsMode = Mth.clamp(data.getTailPhysicsMode(), PhysicsChain.MODE_CLASSIC, PhysicsChain.MODE_REALISTIC);
            double backPitch = physicsMode == PhysicsChain.MODE_REALISTIC ? state.carryAngle : -0.75D;
            Vec3 centerDir = computeBackDirection(player, backPitch);

            if (!state.initialized || teleported) {
                for (int t = 0; t < MAX_TAILS; t++) {
                    state.tails[t].chain.physicsMode = physicsMode;
                    double fanRad = getFanAngleRad(t, activeTails, (float) Math.min(175.0D, data.getTailFanSpread() * state.fanSpreadScale), false);
                    Vec3 baseDir = centerDir;
                    if (fanRad != 0.0D && !superVolumetric) {
                        double cos = Math.cos(fanRad);
                        double sin = Math.sin(fanRad);
                        baseDir = new Vec3(centerDir.x * cos - centerDir.z * sin, centerDir.y, centerDir.x * sin + centerDir.z * cos).normalize();
                    }
                    state.tails[t].chain.reset(root, baseDir, activePhysicalSegments, segmentLength, baseRadius);
                    copyChainToInstance(state.tails[t], root, true, 0.0D);
                }
                state.root = root;
                state.prevRoot = root;
                state.smoothRoot = root;
                state.prevPlayerPos = playerPos;
                state.prevBodyRot = player.yBodyRot;
                state.prevHeadRot = player.yHeadRot;
                state.initialized = true;
            }

            for (int t = 0; t < activeTails; t++) {
                TailChainInstance inst = state.tails[t];
                double fanRad = getFanAngleRad(t, activeTails, (float) Math.min(175.0D, data.getTailFanSpread() * state.fanSpreadScale), false);
                Vec3 baseDir = centerDir;
                if (fanRad != 0.0D && !superVolumetric) {
                    double cos = Math.cos(fanRad);
                    double sin = Math.sin(fanRad);
                    baseDir = new Vec3(centerDir.x * cos - centerDir.z * sin, centerDir.y, centerDir.x * sin + centerDir.z * cos).normalize();
                }

                inst.chain.physicsMode = physicsMode;
                // ★ 1.3.2: передаём цепочке контекстную позу (веер хвостов качается вразнобой):
                inst.chain.carryAngle = state.carryAngle;
                inst.chain.tipCurl = state.tipCurl;
                inst.chain.tension = state.tension;
                inst.chain.lengthSupport = lengthSupport;
                inst.chain.moveBlend = state.moveBlend;
                inst.chain.sneakBlend = state.sneakBlend;
                inst.chain.gaitPhase = state.gaitPhase;
                inst.chain.swayPhase = t * 0.9D;
                inst.chain.turnLash = state.turnLash;
                inst.chain.scareBlend = (physicsMode == PhysicsChain.MODE_REALISTIC) ? state.scareBlend : 0.0D;
                inst.chain.ensureSize(root, baseDir, activePhysicalSegments, segmentLength, baseRadius);
                applySoftTissueCollisionProfile(inst.chain, data, activePhysicalSegments, superVolumetric);
                inst.chain.damping = player.isInWaterOrBubble() ? 0.60D : 0.845D;
                inst.chain.iterations = 11;

                if (data.isAnimate()) {
                    Vec3 gravity = new Vec3(0, player.isFallFlying() ? -0.050D : (player.onGround() ? -0.070D : -0.060D), 0);
                    double baseStiffness = player.onGround() ? 0.45D : 0.36D;
                    // ★ 1.3.0: обвивание вокруг ног — только в реалистичном режиме:
                    double sitAmount = (physicsMode == PhysicsChain.MODE_REALISTIC) ? state.sitBlend : 0.0D;
                    inst.chain.simulateTailRope(player.level(), player, root, rootVelocity, gravity, baseDir, baseStiffness,
                            data.getTailWagMode(), data.getTailWagAxis(), data.getTailWagAmplitude(), data.getTailWagSpeed(), t, sitAmount);
                } else {
                    inst.chain.reset(root, baseDir, activePhysicalSegments, segmentLength, baseRadius);
                    applySoftTissueCollisionProfile(inst.chain, data, activePhysicalSegments, superVolumetric);
                }
                copyChainToInstance(inst, root, false,
                        (physicsMode == PhysicsChain.MODE_REALISTIC) ? 0.30D * state.scareBlend : 0.0D);
            }

            state.root = root;
            state.prevPlayerPos = playerPos;
            state.prevBodyRot = player.yBodyRot;
            state.prevHeadRot = player.yHeadRot;
        return state;
    }
    private void applySoftTissueCollisionProfile(PhysicsChain chain, PlayerEarsTailData data,
                                                 int activeSegments, boolean superVolumetric) {
        int count = Math.min(activeSegments, chain.particles.size());
        double softTissueFraction = superVolumetric ? 1.10D : 0.90D;
        for (int i = 0; i < count; i++) {
            double visualCoreRadius = getVisualRadius(data, i, activeSegments);
            // Align the particle radius used by the floor and inter-tail solver with
            // the visible core; decorative fur remains outside the hard collision.
            chain.particles.get(i).radius = Mth.clamp(
                    visualCoreRadius * softTissueFraction, 0.055D, 0.42D);
            // Use the configured visible profile, not the floor radius: the
            // super-volumetric renderer expands its body by 1.28. Fur strands
            // and LOD are decorative and deliberately do not alter physics.
            chain.particles.get(i).contactRadius = Mth.clamp(
                    visualCoreRadius * (superVolumetric ? 1.28D : 1.0D), 0.045D, 0.49D);
        }
    }

    private Vec3 computeTailRoot(Player player, PlayerEarsTailData data) {
        double bodyYawRad = Math.toRadians(player.yBodyRot);
        double sinBody = Math.sin(bodyYawRad);
        double cosBody = Math.cos(bodyYawRad);

        double zOffsetBlocks = 0.0D;
        double yOffsetBlocks = 0.0D;
        if (data != null) {
            zOffsetBlocks = data.getTailRotX() / 60.0D;
            yOffsetBlocks = data.getTailRotX() / 32.0D;
        }

        // При приседании таз модели уходит назад, а прежний root одновременно опускался
        // и оставался около центральной оси игрока. В ракурсе сзади хвост поэтому визуально
        // выходил между ног. Следуем за крестцом: немного выше и заметно дальше назад.
        boolean crouching = player.isCrouching();
        double totalBackDist = (crouching ? 0.20D : 0.08D) + zOffsetBlocks;
        double x = player.getX() + sinBody * totalBackDist;
        double y = player.getY() + (crouching ? 0.73D : 0.75D) + yOffsetBlocks;
        double z = player.getZ() - cosBody * totalBackDist;
        return new Vec3(x, y, z);
    }

    private Vec3 applyTailOffset(Vec3 root, Player player, float offsetX, float offsetY, float offsetZ) {
        double bodyYawRad = Math.toRadians(player.yBodyRot);
        Vec3 right = new Vec3(Math.cos(bodyYawRad), 0, Math.sin(bodyYawRad));
        Vec3 back = new Vec3(Math.sin(bodyYawRad), 0, -Math.cos(bodyYawRad));
        return root.add(right.scale(offsetX / 16.0D)).add(0, offsetY / 16.0D, 0).add(back.scale(offsetZ / 16.0D));
    }

    private Vec3 computeBackDirection(Player player, double down) {
        double bodyYawRad = Math.toRadians(player.yBodyRot);
        return new Vec3(Math.sin(bodyYawRad), down, -Math.cos(bodyYawRad)).normalize();
    }

    /** The later-ticking player resolves each pair once against already-updated peers. */
    public void resolveTailContacts(Player player) {
        PlayerPhysicsData current=playerData.get(player.getUUID());
        if(current==null || !current.initialized || player.isInvisible() || player.isSpectator())return;
        java.util.List<com.kinetic.earstails.physics.core.TailContactSolver.Group> groups=new java.util.ArrayList<>();
        java.util.List<PhysicsChain> currentChains=new java.util.ArrayList<>();
        for(int t=0;t<current.activeTails;t++)currentChains.add(current.tails[t].chain);
        groups.add(new com.kinetic.earstails.physics.core.TailContactSolver.Group(player.getUUID(),currentChains));
        java.util.List<PlayerPhysicsData> affected=new java.util.ArrayList<>();
        affected.add(current);
        for(Player other:player.level().players()) {
            if(other==player || !other.isAlive() || other.isInvisible() || other.isSpectator())continue;
            PlayerPhysicsData state=playerData.get(other.getUUID());
            if(state==null || !state.initialized || state.contactTick!=current.contactTick)continue;
            java.util.List<PhysicsChain> chains=new java.util.ArrayList<>();
            for(int t=0;t<state.activeTails;t++)chains.add(state.tails[t].chain);
            groups.add(new com.kinetic.earstails.physics.core.TailContactSolver.Group(other.getUUID(),chains));
            affected.add(state);
        }
        com.kinetic.earstails.physics.core.TailContactSolver.resolveForOwner(player.level(),groups,player.getUUID());
        for(PlayerPhysicsData state:affected) for(int t=0;t<state.activeTails;t++)
            copyChainToInstance(state.tails[t],state.root,false,state.tails[t].chain.physicsMode==PhysicsChain.MODE_REALISTIC?.30D*state.scareBlend:0D);
    }

    private void copyChainToInstance(TailChainInstance inst, Vec3 root, boolean initializePrevious, double puff) {
        for (int i = 0; i < MAX_PHYSICAL_SEGMENTS; i++) {
            int source = Math.min(i, Math.max(0, inst.chain.particles.size() - 1));
            Vec3 point = inst.chain.particles.isEmpty() ? root : inst.chain.getPoint(source);
            // ★ 1.3.2: puff>0 — «шерсть дыбом» при испуге (пилоэрекция у кошек):
            double radius = inst.chain.particles.isEmpty() ? 0.20D : inst.chain.getRadius(source) * (1.0D + puff);
            boolean ground = !inst.chain.particles.isEmpty() && inst.chain.isGround(source);

            inst.points[i] = point;
            if (initializePrevious || inst.prevPoints[i] == null) inst.prevPoints[i] = point;
            inst.worldX[i] = point.x;
            inst.worldY[i] = point.y;
            inst.worldZ[i] = point.z;
            inst.worldRadius[i] = radius;
            inst.isGround[i] = ground;
        }
    }

    public static double getFanAngleRad(int t, int activeTails, float spreadDeg, boolean superVolumetric) {
        if (superVolumetric) {
            if (t == 1) return Math.toRadians(4.0D);
            if (t == 2) return Math.toRadians(-4.0D);
            return 0.0D;
        }
        if (activeTails <= 1) return 0.0D;
        double spread = Math.toRadians(spreadDeg);
        return (t - (activeTails - 1) / 2.0D) * (spread / (activeTails - 1));
    }

    public static double getVisualRadius(PlayerEarsTailData data, int segment, int activeSegments) {
        double t = activeSegments <= 1 ? 0.0D : segment / (double) (activeSegments - 1);
        if (data.getTailShapeProfile() != 0) return com.kinetic.earstails.physics.SpeciesGeometry.radius(data.getTailShapeProfile(), t, data.getTailScaleX());
        double taper = Mth.clamp(data.getTailTaper(), 0.35D, 1.45D);
        double taperFactor = (taper - 0.35D) / (1.45D - 0.35D);

        // Fox-plume profile: ★ 1.3.4 — толстый корень-«падоб» (настоящий хвост шире всего
        // у основания, у крестца) → пышная кисть в середине → заострённый кончик.
        // Раньше корень был тоньше середины в 3 раза (0.105) — хвост выглядел палкой,
        // воткнутой в спину, плюс его расталкивал цилиндр тела → «бугорок».
        double rootToPlume = smoothstep(0.0D, 0.20D, t);
        double tipFade = smoothstep(0.64D, 1.0D, t);
        double plumeRadius = Mth.lerp(rootToPlume, 0.170D, 0.325D);
        double pointedTipRadius = Mth.lerp(taperFactor, 0.035D, 0.125D);
        double profile = Mth.lerp(tipFade, plumeRadius, pointedTipRadius);
        profile *= data.getTailScaleX();
        return Mth.clamp(profile, 0.045D, 0.38D);
    }

    private static double smoothstep(double edge0, double edge1, double x) {
        double t = Mth.clamp((x - edge0) / (edge1 - edge0), 0.0D, 1.0D);
        return t * t * (3.0D - 2.0D * t);
    }

}
