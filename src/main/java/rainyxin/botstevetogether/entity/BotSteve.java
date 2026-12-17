package rainyxin.botstevetogether.entity;

import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import rainyxin.botstevetogether.inventory.ContainerInsertion;
import rainyxin.botstevetogether.ai.TaskSelector;
import rainyxin.botstevetogether.BotGeneration;
import rainyxin.botstevetogether.BotSteveTogether;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Common persistent entity state and owner-following behavior shared by all roles. */
public final class BotSteve extends PathfinderMob {
    public enum Role { WORKER, DEFENSE, ANIMAL }
    private static final java.util.List<net.minecraft.tags.TagKey<net.minecraft.world.item.Item>> ANIMAL_FOOD = java.util.List.of(
            ItemTags.BEE_FOOD, ItemTags.SNIFFER_FOOD, ItemTags.FOX_FOOD, ItemTags.COW_FOOD,
            ItemTags.GOAT_FOOD, ItemTags.SHEEP_FOOD, ItemTags.WOLF_FOOD, ItemTags.CAT_FOOD,
            ItemTags.HORSE_FOOD, ItemTags.CAMEL_FOOD, ItemTags.ARMADILLO_FOOD, ItemTags.CHICKEN_FOOD,
            ItemTags.FROG_FOOD, ItemTags.LLAMA_FOOD, ItemTags.OCELOT_FOOD, ItemTags.PANDA_FOOD,
            ItemTags.PIG_FOOD, ItemTags.RABBIT_FOOD, ItemTags.STRIDER_FOOD, ItemTags.TURTLE_FOOD,
            ItemTags.AXOLOTL_FOOD, ItemTags.NAUTILUS_FOOD);
    private final SimpleContainer inventory = new SimpleContainer(36);
    private long generation;
    private UUID ownerId;
    private Role role = Role.WORKER;

    public BotSteve(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        for (EquipmentSlot slot : new EquipmentSlot[] { EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) setGuaranteedDrop(slot);
        getNavigation().setCanFloat(true);
        setPathfindingMalus(PathType.WATER, 0.0f);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0f);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    public void initialize(UUID ownerId, Role role) {
        this.ownerId = java.util.Objects.requireNonNull(ownerId);
        this.role = java.util.Objects.requireNonNull(role);
        if (level() instanceof ServerLevel serverLevel) generation = BotGeneration.get(serverLevel.getServer()).value();
    }

    public Role role() { return role; }
    public Player owner() { return ownerId == null ? null : level().getPlayerByUUID(ownerId); }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new TacticalMeleeGoal());
        goalSelector.addGoal(3, new FeedAnimalsGoal());
        goalSelector.addGoal(4, new RoutineGoal());
        goalSelector.addGoal(8, new RandomStrollGoal(this, 1.2, 40) {
            @Override public boolean canUse() { return nearOwner() && super.canUse(); }
            @Override public boolean canContinueToUse() { return nearOwner() && super.canContinueToUse(); }
        });
        targetSelector.addGoal(1, new BalancedTargetGoal());
    }

    @Override public boolean canBreatheUnderwater() { return true; }

    @Override public void remove(net.minecraft.world.entity.Entity.RemovalReason reason) {
        if (!level().isClientSide()) WorkReservations.forLevel(level()).releaseAll(getUUID());
        super.remove(reason);
    }

    @Override public void tick() {
        if (level() instanceof ServerLevel serverLevel
                && generation != BotGeneration.get(serverLevel.getServer()).value()) {
            discard();
            return;
        }
        if (level() instanceof ServerLevel serverLevel && tickCount % 10 == 0
                && teleportNearOwner(serverLevel)) return;
        if (level() instanceof ServerLevel serverLevel && tickCount % 20 == 0)
            serverLevel.getChunkSource().addTicketWithRadius(BotSteveTogether.BOT_TICKET, chunkPosition(), 2);
        if (!isSprinting()) setSprinting(true);
        super.tick();
    }

    @Override protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (tickCount % 20 != 0) return;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            var equippable = stack.get(DataComponents.EQUIPPABLE);
            if (equippable == null || !equippable.slot().isArmor()) continue;
            String kind = equipmentKind(stack);
            ItemStack current = getItemBySlot(equippable.slot());
            if (current.isEmpty() || equipmentScore(stack, kind) > equipmentScore(current, kind))
                equipFromInventory(slot, equippable.slot());
        }
        if (role == Role.DEFENSE && getTarget() != null) {
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack candidate = inventory.getItem(slot);
                if (candidate.is(ItemTags.SWORDS) && (!getMainHandItem().is(ItemTags.SWORDS)
                        || equipmentScore(candidate, "sword") > equipmentScore(getMainHandItem(), "sword")))
                    equipFromInventory(slot);
            }
        }
    }

    private boolean nearOwner() {
        Player player = owner();
        return player != null && distanceToSqr(player) < 90.0 * 90.0;
    }

    private boolean teleportNearOwner(ServerLevel currentLevel) {
        if (ownerId == null) return false;
        var player = currentLevel.getServer().getPlayerList().getPlayer(ownerId);
        if (player == null || !player.isAlive() || player.isSpectator()) return false;
        ServerLevel destination = player.level();
        boolean sameDimension = destination == currentLevel;
        if (!TeleportRules.needsReturn(sameDimension, sameDimension ? distanceToSqr(player) : 0)) return false;

        BlockPos origin = player.blockPosition();
        int[] heights = {0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5, 6, -6};
        for (int radius = 2; radius <= 8; radius++) {
            for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != radius) continue;
                for (int dy : heights) {
                    BlockPos pos = origin.offset(x, dy, z);
                    if (!destination.hasChunkAt(pos) || !destination.isInWorldBounds(pos)
                            || !destination.isInWorldBounds(pos.below()) || !destination.isInWorldBounds(pos.above())
                            || !destination.getWorldBorder().isWithinBounds(pos)) continue;
                    BlockState floor = destination.getBlockState(pos.below());
                    BlockState feet = destination.getBlockState(pos);
                    BlockState head = destination.getBlockState(pos.above());
                    var feetFluid = destination.getFluidState(pos);
                    var headFluid = destination.getFluidState(pos.above());
                    boolean inWater = feetFluid.is(net.minecraft.tags.FluidTags.WATER);
                    if ((!floor.isSolidRender() && !inWater) || floor.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)
                            || floor.is(net.minecraft.world.level.block.Blocks.CACTUS)
                            || feet.is(BlockTags.FIRE) || head.is(BlockTags.FIRE)
                            || (!feetFluid.isEmpty() && !inWater)
                            || (!headFluid.isEmpty() && !headFluid.is(net.minecraft.tags.FluidTags.WATER))) continue;
                    double xPos = pos.getX() + 0.5, yPos = pos.getY(), zPos = pos.getZ() + 0.5;
                    var box = getBoundingBox().move(xPos - getX(), yPos - getY(), zPos - getZ());
                    if (!destination.getWorldBorder().isWithinBounds(box) || !destination.noCollision(this, box)) continue;
                    getNavigation().stop();
                    if (teleportTo(destination, xPos, yPos, zPos, java.util.Set.of(), getYRot(), getXRot(), false)) return true;
                }
            }
        }
        return false;
    }

    private final class BalancedTargetGoal extends Goal {
        private LivingEntity selected;
        private int rescan;
        BalancedTargetGoal() { setFlags(EnumSet.of(Flag.TARGET)); }
        private boolean valid(LivingEntity enemy, Player player) {
            return enemy != null && enemy.isAlive() && enemy instanceof Enemy && canAttack(enemy)
                    && enemy.distanceToSqr(player) < 100.0 * 100.0;
        }
        private LivingEntity selectTarget() {
            Player player = owner();
            if (role != Role.DEFENSE || player == null || !player.isAlive()) return null;
            var enemies = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(48),
                    enemy -> valid(enemy, player) && (enemy == getTarget() || getSensing().hasLineOfSight(enemy)));
            var guards = level().getEntitiesOfClass(BotSteve.class, player.getBoundingBox().inflate(120),
                    guard -> guard != BotSteve.this && guard.isAlive() && guard.role == Role.DEFENSE
                            && java.util.Objects.equals(guard.ownerId, ownerId));
            var loads = new java.util.IdentityHashMap<LivingEntity, Integer>();
            for (BotSteve guard : guards) {
                LivingEntity target = guard.getTarget();
                if (target != null) loads.merge(target, 1, Integer::sum);
            }
            var candidates = new java.util.ArrayList<GuardAllocation.Candidate<LivingEntity>>();
            for (LivingEntity enemy : enemies)
                candidates.add(new GuardAllocation.Candidate<>(enemy, loads.getOrDefault(enemy, 0),
                        distanceToSqr(enemy), enemy == getTarget()));
            return GuardAllocation.choose(candidates).map(GuardAllocation.Candidate::target).orElse(null);
        }
        @Override public boolean canUse() { selected = selectTarget(); return selected != null; }
        @Override public boolean canContinueToUse() {
            Player player = owner();
            return role == Role.DEFENSE && player != null && valid(getTarget(), player);
        }
        @Override public void start() { setTarget(selected); rescan = 20; }
        @Override public void tick() {
            if (--rescan > 0) return;
            rescan = 20;
            LivingEntity next = selectTarget();
            if (next != null && next != getTarget()) setTarget(next);
        }
        @Override public void stop() { setTarget(null); selected = null; }
    }

    /** Keep attacking with vanilla melee rules while looking for safe flanking steps. */
    private final class TacticalMeleeGoal extends MeleeAttackGoal {
        private int direction = 1;
        private int repositionCooldown;

        TacticalMeleeGoal() { super(BotSteve.this, 1.2, true); }
        @Override public boolean canUse() { return role == Role.DEFENSE && super.canUse(); }
        @Override public boolean canContinueToUse() { return role == Role.DEFENSE && super.canContinueToUse(); }
        @Override public void start() { super.start(); direction = getRandom().nextBoolean() ? 1 : -1; repositionCooldown = 0; }
        @Override public void tick() {
            super.tick();
            LivingEntity enemy = getTarget();
            Player player = owner();
            if (enemy == null || player == null || --repositionCooldown > 0) return;
            repositionCooldown = 8;
            for (int attempt = 0; attempt < 2; attempt++) {
                int side = attempt == 0 ? direction : -direction;
                var offset = CombatFootwork.choose(getX() - enemy.getX(), getZ() - enemy.getZ(),
                        side, getTicksUntilNextAttack());
                if (offset == null) return;
                BlockPos step = BlockPos.containing(getX() + offset.x(), getY(), getZ() + offset.z());
                if (!level().hasChunkAt(step) || !getNavigation().isStableDestination(step)
                        || player.distanceToSqr(step.getX() + 0.5, step.getY(), step.getZ() + 0.5) > 95 * 95) continue;
                Path path = getNavigation().createPath(step, 0);
                if (path != null && path.canReach() && path.getNodeCount() > 1) {
                    getNavigation().moveTo(path, 1.15);
                    direction = side;
                    return;
                }
            }
            direction = -direction;
        }
    }

    /** Chooses reachable routine work by route length; combat and owner recovery preempt it. */
    private final class RoutineGoal extends Goal {
        private final CollectItemsGoal collect = new CollectItemsGoal();
        private final DepositGoal deposit = new DepositGoal();
        private final GiveOwnerGoal deliver = new GiveOwnerGoal();
        private final ChopTreeGoal chop = new ChopTreeGoal();
        private final MineOreGoal mine = new MineOreGoal();
        private Goal active;

        RoutineGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public boolean canUse() {
            var candidates = new java.util.ArrayList<TaskSelector.Candidate>();
            var goals = new java.util.HashMap<String, Goal>();
            if (collect.canUse()) add(candidates, goals, "collect", collect, collect.path);
            if (deposit.canUse()) add(candidates, goals, "deposit", deposit, deposit.path);
            if (deliver.canUse()) add(candidates, goals, "deliver", deliver, deliver.path);
            if (chop.canUse()) add(candidates, goals, "chop", chop, chop.path);
            if (mine.canUse()) add(candidates, goals, "mine", mine, mine.path);
            active = TaskSelector.choose(candidates, null).map(candidate -> goals.get(candidate.id())).orElse(null);
            return active != null;
        }
        private void add(java.util.List<TaskSelector.Candidate> candidates, java.util.Map<String, Goal> goals,
                         String id, Goal goal, Path route) {
            candidates.add(new TaskSelector.Candidate(id, TaskSelector.Priority.ROUTINE, route.getNodeCount()));
            goals.put(id, goal);
        }
        @Override public boolean canContinueToUse() { return active != null && active.canContinueToUse(); }
        @Override public void start() {
            // Candidate path searches update navigation's target; restore the selected target
            // before starting so later recomputations cannot head to another candidate.
            getNavigation().stop();
            Path chosen = null;
            if (active == collect && collect.item != null) chosen = collect.path = getNavigation().createPath(collect.item, 1);
            else if (active == deposit && deposit.target != null) chosen = deposit.path = getNavigation().createPath(deposit.target, 1);
            else if (active == deliver && owner() != null) chosen = deliver.path = getNavigation().createPath(owner(), 1);
            else if (active == chop && chop.target != null) chosen = chop.path = getNavigation().createPath(chop.target, 1);
            else if (active == mine && mine.target != null) chosen = mine.path = getNavigation().createPath(mine.target, 2);
            if (chosen == null || !chosen.canReach()) { active = null; return; }
            active.start();
        }
        @Override public void tick() { if (active != null) active.tick(); }
        @Override public void stop() { if (active != null) active.stop(); active = null; }
    }

    @Override protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (ownerId != null) output.putString("Owner", ownerId.toString());
        output.putString("Role", role.name());
        output.putLong("BotGeneration", generation);
        ContainerHelper.saveAllItems(output, inventory.getItems());
    }

    @Override protected void dropCustomDeathLoot(ServerLevel level,
            net.minecraft.world.damagesource.DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        net.minecraft.world.Containers.dropContents(level, this, inventory);
        inventory.clearContent();
    }

    @Override protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        var followRange = getAttribute(Attributes.FOLLOW_RANGE);
        if (followRange != null) followRange.setBaseValue(48.0);
        ContainerHelper.loadAllItems(input, inventory.getItems());
        generation = input.getLongOr("BotGeneration", 0L);
        try { ownerId = UUID.fromString(input.getStringOr("Owner", "")); }
        catch (IllegalArgumentException ignored) { ownerId = null; }
        try { role = Role.valueOf(input.getStringOr("Role", "WORKER")); }
        catch (IllegalArgumentException ignored) { role = Role.WORKER; }
    }

    private String equipmentKind(ItemStack stack) {
        if (stack.is(ItemTags.AXES)) return "axe";
        if (stack.is(ItemTags.PICKAXES)) return "pickaxe";
        if (stack.is(ItemTags.SWORDS)) return "sword";
        if (stack.is(ItemTags.SHOVELS)) return "shovel";
        if (stack.is(ItemTags.HOES)) return "hoe";
        var equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable != null && equippable.slot().isArmor()) return "armor_" + equippable.slot().getName();
        return null;
    }

    private double equipmentScore(ItemStack stack, String kind) {
        if (stack.isEmpty()) return Double.NEGATIVE_INFINITY;
        double[] attributeScore = {0};
        EquipmentSlot slot = kind.startsWith("armor_")
                ? stack.get(DataComponents.EQUIPPABLE).slot() : EquipmentSlot.MAINHAND;
        stack.forEachModifier(slot, (attribute, modifier) -> {
            if (attribute.equals(Attributes.ATTACK_DAMAGE) || attribute.equals(Attributes.ARMOR)
                    || attribute.equals(Attributes.ARMOR_TOUGHNESS))
                attributeScore[0] += modifier.amount();
        });
        double result = attributeScore[0] * 100.0;
        if (kind.equals("pickaxe")) {
            BlockState diamondOre = net.minecraft.world.level.block.Blocks.DIAMOND_ORE.defaultBlockState();
            result += stack.isCorrectToolForDrops(diamondOre) ? 1000 : 0;
            result += miningSpeed(stack, diamondOre) * 10;
        } else if (kind.equals("axe")) {
            result += miningSpeed(stack, net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState()) * 10;
        }
        if (kind.startsWith("armor_")) {
            result += enchantmentLevel(stack, net.minecraft.world.item.enchantment.Enchantments.PROTECTION) * 50.0;
            result += enchantmentLevel(stack, net.minecraft.world.item.enchantment.Enchantments.FIRE_PROTECTION) * 10.0;
            result += enchantmentLevel(stack, net.minecraft.world.item.enchantment.Enchantments.BLAST_PROTECTION) * 10.0;
            result += enchantmentLevel(stack, net.minecraft.world.item.enchantment.Enchantments.PROJECTILE_PROTECTION) * 10.0;
        }
        if (kind.equals("sword"))
            result += enchantmentLevel(stack, net.minecraft.world.item.enchantment.Enchantments.SHARPNESS) * 50.0;
        if (stack.isDamageableItem() && stack.getMaxDamage() > 0)
            result += (double) (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
        return result;
    }

    private int enchantmentLevel(ItemStack stack, net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key) {
        for (var entry : stack.getEnchantments().entrySet()) if (entry.getKey().is(key)) return entry.getIntValue();
        return 0;
    }

    private float miningSpeed(ItemStack stack, BlockState state) {
        float speed = Math.max(1, stack.getDestroySpeed(state));
        int efficiency = enchantmentLevel(stack, net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY);
        if (speed > 1 && efficiency > 0) speed += efficiency * efficiency + 1;
        return speed;
    }

    private boolean retain(ItemStack stack) {
        if (role == Role.ANIMAL && ANIMAL_FOOD.stream().anyMatch(stack::is)) return true;
        String kind = equipmentKind(stack);
        if (kind == null) return false;
        ItemStack equipped = kind.startsWith("armor_")
                ? getItemBySlot(stack.get(DataComponents.EQUIPPABLE).slot()) : getMainHandItem();
        double best = kind.equals(equipmentKind(equipped)) ? equipmentScore(equipped, kind) : Double.NEGATIVE_INFINITY;
        ItemStack chosen = null;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack candidate = inventory.getItem(slot);
            if (!kind.equals(equipmentKind(candidate))) continue;
            double score = equipmentScore(candidate, kind);
            if (score > best) { best = score; chosen = candidate; }
        }
        return chosen == stack;
    }

    private Container doubleChest(BlockPos pos) {
        if (!level().hasChunkAt(pos)) return null;
        BlockState state = level().getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock chest)
                || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) return null;
        Container result = ChestBlock.getContainer(chest, state, level(), pos, false);
        return result != null && result.getContainerSize() == 54 ? result : null;
    }

    private boolean hasDepositFor(Container destination) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && !retain(stack) && ContainerInsertion.canInsert(destination, stack)) return true;
        }
        return false;
    }

    private int foodSlot(Animal animal) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && animal.isFood(stack) && canKeepFoodRemainder(slot, stack)) return slot;
        }
        return -1;
    }

    private boolean canKeepFoodRemainder(int foodSlot, ItemStack food) {
        var useRemainder = food.get(DataComponents.USE_REMAINDER);
        if (useRemainder == null) return true;
        ItemStack remainder = useRemainder.convertInto().create();
        int needed = remainder.getCount();
        for (int slot = 0; slot < inventory.getContainerSize() && needed > 0; slot++) {
            ItemStack current = inventory.getItem(slot);
            if (slot == foodSlot && current.getCount() == 1) current = ItemStack.EMPTY;
            if (!inventory.canPlaceItem(slot, remainder)) continue;
            if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, remainder)) continue;
            int limit = Math.min(remainder.getMaxStackSize(), inventory.getMaxStackSize(remainder));
            needed -= Math.min(needed, Math.max(0, limit - current.getCount()));
        }
        return needed == 0;
    }

    private boolean canFeed(Animal animal) {
        return animal.canAgeUp() || (animal.getAge() == 0 && animal.canFallInLove());
    }

    private int pickaxeFor(BlockState state) {
        ItemStack held = getMainHandItem();
        int bestSlot = held.is(ItemTags.PICKAXES) && held.isCorrectToolForDrops(state) ? -2 : -1;
        double best = bestSlot == -2 ? equipmentScore(held, "pickaxe") : Double.NEGATIVE_INFINITY;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(ItemTags.PICKAXES) && stack.isCorrectToolForDrops(state)
                    && (held.isEmpty() || stack.getCount() == 1 || inventory.canAddItem(held))
                    && equipmentScore(stack, "pickaxe") > best) {
                best = equipmentScore(stack, "pickaxe"); bestSlot = slot;
            }
        }
        return bestSlot;
    }

    private boolean hasPickaxe() {
        if (getMainHandItem().is(ItemTags.PICKAXES)) return true;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++)
            if (inventory.getItem(slot).is(ItemTags.PICKAXES)) return true;
        return false;
    }

    private int axeSlot() {
        int bestSlot = getMainHandItem().is(ItemTags.AXES) ? -2 : -1;
        double best = bestSlot == -2 ? equipmentScore(getMainHandItem(), "axe") : Double.NEGATIVE_INFINITY;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(ItemTags.AXES) && (getMainHandItem().isEmpty() || stack.getCount() == 1
                    || inventory.canAddItem(getMainHandItem())) && equipmentScore(stack, "axe") > best) {
                best = equipmentScore(stack, "axe"); bestSlot = slot;
            }
        }
        return bestSlot;
    }

    private final class ChopTreeGoal extends Goal {
        private BlockPos target;
        private BlockState expected;
        private Path path;
        private int elapsed;
        private int duration;
        private int searchOffset;
        private long nextScan = -1;
        ChopTreeGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() {
            if (role != Role.WORKER) return false;
            long now = level().getGameTime();
            if (nextScan < 0) nextScan = now + getRandom().nextInt(40);
            if (now < nextScan) return false;
            nextScan = now + 60 + getRandom().nextInt(40);
            BlockPos center = blockPosition();
            var roots = new java.util.ArrayList<BlockPos>();
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-20, -6, -20), center.offset(20, 6, 20))) {
                if (level().hasChunkAt(pos) && TreeSafety.isWorkable(level().getBlockState(pos))
                        && WorkReservations.forLevel(level()).canClaim(java.util.List.of(pos), getUUID(), level().getGameTime()))
                    roots.add(pos.immutable());
            }
            roots.sort(java.util.Comparator.comparingDouble(pos -> pos.distSqr(center)));
            int rootCount = roots.size();
            int rootLimit = Math.min(48, rootCount);
            int rootStart = rootCount == 0 ? 0 : Math.floorMod(searchOffset, rootCount);
            searchOffset = rootCount == 0 ? 0 : (rootStart + rootLimit) % rootCount;
            var inspected = new java.util.HashSet<BlockPos>();
            for (int i = 0; i < rootLimit; i++) {
                BlockPos root = roots.get((rootStart + i) % rootCount);
                if (inspected.contains(root)) continue;
                var logs = TreeSafety.inspect(level(), root);
                inspected.addAll(logs);
                if (logs.isEmpty() || !WorkReservations.forLevel(level()).canClaim(logs, getUUID(), level().getGameTime())) continue;
                logs.sort(java.util.Comparator.comparingDouble(pos -> pos.distSqr(center)));
                for (BlockPos log : logs.subList(0, Math.min(8, logs.size()))) {
                    Path candidate = getNavigation().createPath(log, 1);
                    if (candidate != null && candidate.canReach()) {
                        target = log; expected = level().getBlockState(log); path = candidate; return true;
                    }
                }
            }
            return false;
        }
        @Override public boolean canContinueToUse() {
            return role == Role.WORKER && target != null && level().hasChunkAt(target)
                    && level().getBlockState(target).equals(expected)
                    && (distanceToSqr(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) <= 9.0
                            || (!getNavigation().isDone() && !getNavigation().isStuck()))
                    && distanceToSqr(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) < 32 * 32;
        }
        private java.util.List<BlockPos> reserved = java.util.List.of();
        @Override public void start() {
            elapsed = 0; duration = 0;
            reserved = TreeSafety.inspect(level(), target);
            if (reserved.isEmpty() || !WorkReservations.forLevel(level()).claim(reserved, getUUID(), level().getGameTime())) {
                reserved = java.util.List.of(); target = null; return;
            }
            getNavigation().moveTo(path, 1.0);
        }
        @Override public void tick() {
            if (target != null && !WorkReservations.forLevel(level()).claim(reserved, getUUID(), level().getGameTime())) { target = null; return; }
            if (target == null || distanceToSqr(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) > 9.0) return;
            getNavigation().stop();
            getLookControl().setLookAt(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5);
            if (duration == 0) {
                int axe = axeSlot();
                if (axe >= 0) equipFromInventory(axe);
                else if (axe == -1 && !getMainHandItem().isEmpty()) {
                    ItemStack remaining = ContainerInsertion.insert(inventory, getMainHandItem());
                    setItemSlot(EquipmentSlot.MAINHAND, remaining);
                }
                float speed = miningSpeed(getMainHandItem(), expected);
                duration = Math.max(5, Math.min(300, (int) Math.ceil(expected.getDestroySpeed(level(), target) * 30 / speed)));
            }
            if (++elapsed % 5 == 0) swingForAttack(InteractionHand.MAIN_HAND);
            level().destroyBlockProgress(getId(), target, Math.min(9, elapsed * 10 / duration));
            if (elapsed >= duration && level() instanceof ServerLevel server) {
                var tree = new java.util.ArrayList<>(TreeSafety.inspect(server, target));
                tree.sort(java.util.Comparator.<BlockPos>comparingInt(pos -> pos.getY()).reversed());
                for (BlockPos log : tree) {
                    BlockState state = server.getBlockState(log);
                    if (!reserved.contains(log) || !TreeSafety.isWorkable(state) || state.getDestroySpeed(server, log) < 0) continue;
                    if (breakWithHeldTool(server, log, state) && !getMainHandItem().isEmpty()
                            && getMainHandItem().isDamageableItem())
                        getMainHandItem().hurtAndBreak(1, BotSteve.this, EquipmentSlot.MAINHAND);
                }
                level().destroyBlockProgress(getId(), target, -1);
                nextScan = level().getGameTime() + 5;
                target = null;
            }
        }
        @Override public void stop() {
            if (target != null) level().destroyBlockProgress(getId(), target, -1);
            WorkReservations.forLevel(level()).release(reserved, getUUID()); reserved = java.util.List.of();
            getNavigation().stop(); target = null; path = null; expected = null;
        }
    }

    private boolean equipFromInventory(int slot) {
        return equipFromInventory(slot, EquipmentSlot.MAINHAND);
    }

    private boolean equipFromInventory(int slot, EquipmentSlot equipmentSlot) {
        if (slot == -2) return true;
        if (slot < 0) return false;
        ItemStack old = getItemBySlot(equipmentSlot);
        ItemStack candidate = inventory.getItem(slot);
        if (!old.isEmpty() && candidate.getCount() != 1 && !inventory.canAddItem(old)) return false;
        ItemStack selected = inventory.removeItem(slot, 1);
        if (selected.isEmpty()) return false;
        setItemSlot(equipmentSlot, selected);
        if (!old.isEmpty()) {
            ItemStack remainder = ContainerInsertion.insert(inventory, old);
            if (!remainder.isEmpty()) throw new IllegalStateException("No space for replaced tool");
        }
        return true;
    }

    private boolean breakWithHeldTool(ServerLevel level, BlockPos pos, BlockState expected) {
        if (TreeSafety.isProtected(expected) || !level.mayInteract(this, pos) || !level.getBlockState(pos).equals(expected)) return false;
        var blockEntity = expected.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        ItemStack tool = getMainHandItem().copy();
        if (!level.destroyBlock(pos, false, this)) return false;
        net.minecraft.world.level.block.Block.dropResources(expected, level, pos, blockEntity, this, tool);
        return true;
    }

    private final class MineOreGoal extends Goal {
        private BlockPos target;
        private BlockState expected;
        private Path path;
        private int scanCooldown;
        private int elapsed;
        private int duration;
        private int searchOffset;
        MineOreGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() {
            if (role != Role.WORKER || !hasPickaxe() || --scanCooldown > 0) return false;
            scanCooldown = 20 + getRandom().nextInt(20);
            var candidates = new java.util.ArrayList<BlockPos>();
            BlockPos center = blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-20, -6, -20), center.offset(20, 6, 20))) {
                if (!level().hasChunkAt(pos)) continue;
                BlockState state = level().getBlockState(pos);
                if (state.is(BlockTags.ORES) && !TreeSafety.isProtected(state) && state.getDestroySpeed(level(), pos) >= 0
                        && pickaxeFor(state) != -1 && WorkReservations.forLevel(level()).canClaim(java.util.List.of(pos), getUUID(), level().getGameTime()))
                    candidates.add(pos.immutable());
            }
            candidates.sort(java.util.Comparator.comparingDouble(pos -> pos.distSqr(center)));
            int candidateCount = candidates.size();
            int candidateLimit = Math.min(48, candidateCount);
            int candidateStart = candidateCount == 0 ? 0 : Math.floorMod(searchOffset, candidateCount);
            searchOffset = candidateCount == 0 ? 0 : (candidateStart + candidateLimit) % candidateCount;
            for (int i = 0; i < candidateLimit; i++) {
                BlockPos pos = candidates.get((candidateStart + i) % candidateCount);
                Path candidate = getNavigation().createPath(pos, 2);
                if (candidate != null && candidate.canReach()) {
                    target = pos; expected = level().getBlockState(pos); path = candidate; return true;
                }
            }
            return false;
        }
        @Override public boolean canContinueToUse() {
            return role == Role.WORKER && target != null && level().hasChunkAt(target)
                    && level().getBlockState(target).equals(expected) && pickaxeFor(expected) != -1
                    && (distanceToSqr(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) <= 9.0
                            || (!getNavigation().isDone() && !getNavigation().isStuck()))
                    && distanceToSqr(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) < 32 * 32;
        }
        private java.util.List<BlockPos> reserved = java.util.List.of();
        @Override public void start() {
            elapsed = 0; duration = 0;
            reserved = java.util.List.of(target);
            if (!WorkReservations.forLevel(level()).claim(reserved, getUUID(), level().getGameTime())) {
                reserved = java.util.List.of(); target = null; return;
            }
            getNavigation().moveTo(path, 1.0);
        }
        @Override public void tick() {
            if (target != null && !WorkReservations.forLevel(level()).claim(reserved, getUUID(), level().getGameTime())) { target = null; return; }
            if (target == null || distanceToSqr(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) > 9.0) return;
            getNavigation().stop();
            getLookControl().setLookAt(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5);
            if (duration == 0) {
                if (!equipFromInventory(pickaxeFor(expected))) { target = null; return; }
                float speed = miningSpeed(getMainHandItem(), expected);
                duration = Math.max(5, Math.min(300, (int) Math.ceil(expected.getDestroySpeed(level(), target) * 30 / speed)));
            }
            if (++elapsed % 5 == 0) swingForAttack(InteractionHand.MAIN_HAND);
            level().destroyBlockProgress(getId(), target, Math.min(9, elapsed * 10 / duration));
            if (elapsed >= duration && level() instanceof ServerLevel server) {
                if (getMainHandItem().is(ItemTags.PICKAXES) && getMainHandItem().isCorrectToolForDrops(expected)
                        && breakWithHeldTool(server, target, expected))
                    getMainHandItem().hurtAndBreak(1, BotSteve.this, EquipmentSlot.MAINHAND);
                level().destroyBlockProgress(getId(), target, -1);
                scanCooldown = 0;
                target = null;
            }
        }
        @Override public void stop() {
            if (target != null) level().destroyBlockProgress(getId(), target, -1);
            WorkReservations.forLevel(level()).release(reserved, getUUID()); reserved = java.util.List.of();
            getNavigation().stop(); target = null; path = null; expected = null;
        }
    }

    private final class FeedAnimalsGoal extends Goal {
        private Animal animal;
        private Path path;
        private int scanCooldown;
        private int recalcCooldown;
        private int searchOffset;
        FeedAnimalsGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() {
            if (role != Role.ANIMAL || inventory.isEmpty() || --scanCooldown > 0) return false;
            scanCooldown = 20;
            var candidates = level().getEntitiesOfClass(Animal.class, getBoundingBox().inflate(24),
                    candidate -> candidate.isAlive() && canFeed(candidate) && foodSlot(candidate) >= 0);
            candidates.sort(java.util.Comparator.comparingDouble(BotSteve.this::distanceToSqr));
            int size = candidates.size(), limit = Math.min(8, size);
            int start = size == 0 ? 0 : Math.floorMod(searchOffset, size);
            searchOffset = size == 0 ? 0 : (start + limit) % size;
            for (int i = 0; i < limit; i++) {
                Animal candidate = candidates.get((start + i) % size);
                Path next = getNavigation().createPath(candidate, 1);
                if (next != null && next.canReach()) { animal = candidate; path = next; return true; }
            }
            return false;
        }
        @Override public boolean canContinueToUse() {
            return role == Role.ANIMAL && animal != null && animal.isAlive() && canFeed(animal)
                    && foodSlot(animal) >= 0 && distanceToSqr(animal) < 40 * 40 && !getNavigation().isStuck();
        }
        @Override public void start() { getNavigation().moveTo(path, 1.0); recalcCooldown = 20; }
        @Override public void tick() {
            if (animal == null) return;
            getLookControl().setLookAt(animal);
            if (distanceToSqr(animal) < 4.0) {
                int slot = foodSlot(animal);
                if (slot >= 0 && canFeed(animal)) {
                    ItemStack food = inventory.getItem(slot);
                    var useRemainder = food.get(DataComponents.USE_REMAINDER);
                    ItemStack remainder = useRemainder == null ? ItemStack.EMPTY : useRemainder.convertInto().create();
                    inventory.removeItem(slot, 1);
                    if (!remainder.isEmpty() && !ContainerInsertion.insert(inventory, remainder).isEmpty())
                        throw new IllegalStateException("No space for food remainder");
                    if (animal.canAgeUp()) animal.ageUp(net.minecraft.world.entity.AgeableMob.getSpeedUpSecondsWhenFeeding(-animal.getAge()), true);
                    else animal.setInLove(owner());
                }
                animal = null;
            } else if (--recalcCooldown <= 0) {
                recalcCooldown = 20;
                Path next = getNavigation().createPath(animal, 1);
                if (next == null || !next.canReach()) animal = null;
                else getNavigation().moveTo(next, 1.0);
            }
        }
        @Override public void stop() { getNavigation().stop(); animal = null; path = null; }
    }
    private boolean hasNearbyLargeChest() {
        BlockPos center = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-16, -6, -16), center.offset(16, 6, 16))) {
            if (!level().hasChunkAt(pos)) continue;
            BlockState state = level().getBlockState(pos);
            if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) return true;
        }
        return false;
    }

    private boolean ownerCanAccept(Player player, ItemStack offered) {
        for (int slot = 0; slot < 36; slot++) {
            ItemStack current = player.getInventory().getItem(slot);
            if (current.isEmpty() || (ItemStack.isSameItemSameComponents(current, offered)
                    && current.getCount() < current.getMaxStackSize())) return true;
        }
        return false;
    }

    private boolean hasOwnerDelivery(Player player) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && !retain(stack) && ownerCanAccept(player, stack)) return true;
        }
        return false;
    }

    private final class GiveOwnerGoal extends Goal {
        private Path path;
        private int scanCooldown;
        private int recalcCooldown;
        GiveOwnerGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() {
            if (inventory.isEmpty() || --scanCooldown > 0) return false;
            scanCooldown = 20;
            Player player = owner();
            if (player == null || !player.isAlive() || !hasOwnerDelivery(player) || hasNearbyLargeChest()) return false;
            path = getNavigation().createPath(player, 1);
            return path != null && path.canReach();
        }
        @Override public boolean canContinueToUse() {
            Player player = owner();
            return path != null && player != null && player.isAlive() && hasOwnerDelivery(player)
                    && distanceToSqr(player) < 100 * 100 && !getNavigation().isStuck();
        }
        @Override public void start() { getNavigation().moveTo(path, 1.0); recalcCooldown = 20; }
        @Override public void tick() {
            Player player = owner();
            if (player == null) return;
            if (distanceToSqr(player) <= 4.0) {
                if (hasNearbyLargeChest()) { path = null; return; }
                for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                    ItemStack stack = inventory.getItem(slot);
                    if (stack.isEmpty() || retain(stack) || !ownerCanAccept(player, stack)) continue;
                    ItemEntity dropped = new ItemEntity(level(), getX(), getY() + 0.7, getZ(), stack.copy());
                    dropped.setTarget(player.getUUID());
                    dropped.setThrower(BotSteve.this);
                    dropped.setPickUpDelay(0);
                    if (!level().addFreshEntity(dropped)) break;
                    dropped.playerTouch(player);
                    ItemStack remaining = dropped.isRemoved() ? ItemStack.EMPTY : dropped.getItem().copy();
                    if (!dropped.isRemoved()) dropped.discard();
                    inventory.setItem(slot, remaining);
                    swingForAttack(InteractionHand.MAIN_HAND);
                }
                path = null;
            } else if (--recalcCooldown <= 0) {
                recalcCooldown = 20;
                Path next = getNavigation().createPath(player, 1);
                if (next == null || !next.canReach()) path = null;
                else getNavigation().moveTo(next, 1.0);
            }
        }
        @Override public void stop() { getNavigation().stop(); path = null; }
    }

    private final class DepositGoal extends Goal {
        private BlockPos target;
        private Path path;
        private int scanCooldown;
        DepositGoal() { setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            if (inventory.isEmpty() || --scanCooldown > 0) return false;
            scanCooldown = 30;
            var positions = new java.util.ArrayList<BlockPos>();
            BlockPos center = blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-16, -6, -16), center.offset(16, 6, 16))) {
                if (!level().hasChunkAt(pos)) continue;
                BlockState state = level().getBlockState(pos);
                if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) == ChestType.LEFT)
                    positions.add(pos.immutable());
            }
            positions.sort(java.util.Comparator.comparingDouble(pos -> pos.distSqr(center)));
            for (BlockPos pos : positions) {
                Container chest = doubleChest(pos);
                if (chest == null || !hasDepositFor(chest)) continue;
                Path candidate = getNavigation().createPath(pos, 1);
                if (candidate != null && candidate.canReach()) {
                    target = pos;
                    path = candidate;
                    return true;
                }
            }
            return false;
        }
        @Override public boolean canContinueToUse() {
            return target != null && doubleChest(target) != null && !getNavigation().isStuck()
                    && distanceToSqr(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) < 32 * 32;
        }
        @Override public void start() { getNavigation().moveTo(path, 1.0); }
        @Override public void tick() {
            if (target == null || distanceToSqr(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) > 6.25) return;
            Container chest = doubleChest(target);
            if (chest != null) {
                for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                    ItemStack stack = inventory.getItem(slot);
                    if (!stack.isEmpty() && !retain(stack))
                        inventory.setItem(slot, ContainerInsertion.insert(chest, stack));
                }
            }
            target = null;
        }
        @Override public void stop() { getNavigation().stop(); target = null; path = null; }
    }
    private final class CollectItemsGoal extends Goal {
        private ItemEntity item;
        private Path path;
        private int scanCooldown;
        private int recalcCooldown;
        private int searchOffset;
        CollectItemsGoal() { setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            if (--scanCooldown > 0) return false;
            scanCooldown = 12;
            var candidates = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(24),
                    candidate -> candidate.isAlive() && !candidate.hasPickUpDelay()
                            && inventory.canAddItem(candidate.getItem()));
            candidates.sort(java.util.Comparator.comparingDouble(BotSteve.this::distanceToSqr));
            int size = candidates.size(), limit = Math.min(8, size);
            int start = size == 0 ? 0 : Math.floorMod(searchOffset, size);
            searchOffset = size == 0 ? 0 : (start + limit) % size;
            for (int i = 0; i < limit; i++) {
                ItemEntity candidate = candidates.get((start + i) % size);
                Path candidatePath = getNavigation().createPath(candidate, 1);
                if (candidatePath != null && candidatePath.canReach()) {
                    item = candidate;
                    path = candidatePath;
                    return true;
                }
            }
            return false;
        }
        @Override public boolean canContinueToUse() {
            return item != null && item.isAlive() && !item.hasPickUpDelay()
                    && inventory.canAddItem(item.getItem()) && distanceToSqr(item) < 40 * 40
                    && !getNavigation().isStuck();
        }
        @Override public void start() { getNavigation().moveTo(path, 1.0); recalcCooldown = 20; }
        @Override public void tick() {
            if (item == null) return;
            if (distanceToSqr(item) < 2.25) {
                ItemStack remainder = ContainerInsertion.insert(inventory, item.getItem());
                if (remainder.isEmpty()) item.discard(); else item.setItem(remainder);
                item = null;
            } else if (--recalcCooldown <= 0) {
                recalcCooldown = 20;
                Path next = getNavigation().createPath(item, 1);
                if (next == null || !next.canReach()) item = null;
                else getNavigation().moveTo(next, 1.0);
            }
        }
        @Override public void stop() { getNavigation().stop(); item = null; path = null; }
    }
}
