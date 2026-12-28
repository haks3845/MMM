import React, { useEffect, useRef } from 'react';

const SnowOverlay = ({ isSnowing = true, intensity = 100 }) => {
    const canvasRef = useRef(null);

    useEffect(() => {
        if (!isSnowing) return;

        const canvas = canvasRef.current;
        const ctx = canvas.getContext('2d');
        let animationFrameId;

        // 부모 요소(지도 컨테이너) 크기에 맞춰 캔버스 리사이징
        const resizeCanvas = () => {
            if (canvas && canvas.parentElement) {
                canvas.width = canvas.parentElement.clientWidth;
                canvas.height = canvas.parentElement.clientHeight;
            }
        };

        resizeCanvas();
        window.addEventListener('resize', resizeCanvas);

        // 눈송이 파티클 생성
        const flakes = Array.from({ length: intensity }, () => ({
            x: Math.random() * canvas.width,
            y: Math.random() * canvas.height,
            radius: Math.random() * 3 + 1.5,
            speed: Math.random() * 1.5 + 0.8,
            drift: Math.random() * Math.PI * 2,
            driftSpeed: Math.random() * 0.02 + 0.01,
            opacity: Math.random() * 0.5 + 0.4,
        }));

        const render = () => {
            ctx.clearRect(0, 0, canvas.width, canvas.height);

            flakes.forEach((flake) => {
                ctx.beginPath();
                ctx.arc(flake.x, flake.y, flake.radius, 0, Math.PI * 2);
                ctx.fillStyle = `rgba(255, 255, 255, ${flake.opacity})`;
                ctx.fill();

                // 위치 및 흔들림 업데이트
                flake.drift += flake.driftSpeed;
                flake.x += Math.sin(flake.drift) * 0.8;
                flake.y += flake.speed;


                if (flake.y > canvas.height) {
                    flake.y = -flake.radius;
                    flake.x = Math.random() * canvas.width;
                }

                if (flake.x > canvas.width) {
                    flake.x = 0;
                } else if (flake.x < 0) {
                    flake.x = canvas.width;
                }
            });

            animationFrameId = requestAnimationFrame(render);
        };

        render();

        return () => {
            window.removeEventListener('resize', resizeCanvas);
            cancelAnimationFrame(animationFrameId);
        };
    }, [isSnowing, intensity]);

    if (!isSnowing) return null;

    return (
        <canvas
            ref={canvasRef}
            style={{
                position: 'absolute',
                top: 0,
                left: 0,
                width: '100%',
                height: '100%',
                pointerEvents: 'none',
                zIndex: 10,
                backgroundColor: 'rgba(15, 23, 42, 0.1)',
            }}
        />
    );
};

export default SnowOverlay;
