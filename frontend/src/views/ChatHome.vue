<template>
  <div class="chat-home">
    <div class="welcome">
      <div class="welcome-mark">
        <svg
          viewBox="0 0 48 48"
          fill="none"
          xmlns="http://www.w3.org/2000/svg"
        >
          <circle
            cx="24"
            cy="24"
            r="22"
            fill="url(#home-gradient)"
          />
          <path
            d="M16 20C16 16.6863 18.6863 14 22 14H26C29.3137 14 32 16.6863 32 20V28C32 31.3137 29.3137 34 26 34H22C18.6863 34 16 31.3137 16 28V20Z"
            fill="white"
            fill-opacity="0.9"
          />
          <circle
            cx="21"
            cy="22"
            r="2"
            fill="#6366f1"
          />
          <circle
            cx="27"
            cy="22"
            r="2"
            fill="#6366f1"
          />
          <path
            d="M21 27C21 27 22.5 29 24 29C25.5 29 27 27 27 27"
            stroke="#6366f1"
            stroke-width="2"
            stroke-linecap="round"
          />
          <defs>
            <linearGradient
              id="home-gradient"
              x1="0"
              y1="0"
              x2="48"
              y2="48"
            >
              <stop stop-color="#6366f1" />
              <stop
                offset="1"
                stop-color="#8b5cf6"
              />
            </linearGradient>
          </defs>
        </svg>
        <span class="bubble-deco bubble-a">💬</span>
        <span class="bubble-deco bubble-b">✨</span>
      </div>
      <h2 class="welcome-title">
        乐信，随时开聊
      </h2>
      <p class="welcome-text">
        从左侧选择一位联系人，开始今天的对话
      </p>
    </div>
  </div>
</template>

<script setup lang="ts">
</script>

<style scoped lang="scss">
.chat-home {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  background:
    radial-gradient(circle, rgba(99, 102, 241, 0.05) 1px, transparent 1px) 0 0 / 22px 22px,
    linear-gradient(180deg, #f6f7fc 0%, #f2f3fa 100%);
}

.welcome {
  text-align: center;
  animation: lx-fade-up 0.5s ease-out;
  padding: var(--lx-space-xl);
}

.welcome-mark {
  position: relative;
  width: 88px;
  height: 88px;
  margin: 0 auto var(--lx-space-xl);

  svg {
    width: 100%;
    height: 100%;
    filter: drop-shadow(0 8px 24px rgba(99, 102, 241, 0.3));
    animation: lx-pulse 3s ease-in-out infinite;
  }
}

.bubble-deco {
  position: absolute;
  font-size: 20px;
  animation: deco-float 4s ease-in-out infinite;
}

.bubble-a {
  top: -6px;
  right: -18px;
}

.bubble-b {
  bottom: -2px;
  left: -20px;
  animation-delay: -2s;
}

@keyframes deco-float {
  0%, 100% {
    transform: translateY(0) rotate(0deg);
  }
  50% {
    transform: translateY(-8px) rotate(8deg);
  }
}

.welcome-title {
  font-size: var(--lx-font-size-2xl);
  font-weight: 800;
  color: var(--lx-primary-ink);
  margin: 0 0 var(--lx-space-xs);
  letter-spacing: 0.5px;
}

.welcome-text {
  font-size: var(--lx-font-size-md);
  color: var(--lx-text-secondary);
  margin: 0;
}

@media (max-width: 768px) {
  .welcome-title {
    font-size: var(--lx-font-size-xl);
  }
}
</style>
