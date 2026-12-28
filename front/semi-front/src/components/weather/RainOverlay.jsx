import React, { useEffect, useRef } from 'react';

const RainOverlay = ({ isRaining = true, intensity = 160 }) => {
    const canvasRef = useRef(null);

    useEffect(() => {
        if (!isRaining) return;

        const canvas = canvasRef.current;
        const ctx = canvas.getContext('2d');
        let animationFrameId;

        const resizeCanvas = () => {
            if (canvas && canvas.parentElement) {
                canvas.width = canvas.parentElement.clientWidth;
                canvas.height = canvas.parentElement.clientHeight;
            }
        };

        resizeCanvas();
        window.addEventListener('resize', resizeCanvas);

        const drops = Array.from({ length: intensity }, () => ({
            x: Math.random() * canvas.width,
            y: Math.random() * canvas.height,
            length: Math.random() * 20 + 14,
            speed: Math.random() * 10 + 13,
            opacity: Math.random() * 0.35 + 0.45,
        }));

        const render = () => {
            ctx.clearRect(0, 0, canvas.width, canvas.height);

            drops.forEach((drop) => {
                ctx.beginPath();
                ctx.moveTo(drop.x, drop.y);
                ctx.lineTo(drop.x + 1.8, drop.y + drop.length);

                // 핵심: 밝은 지도 배경과 대비되는 짙은 블루그레이 색상
                ctx.strokeStyle = `rgba(51, 78, 104, ${drop.opacity})`;
                ctx.lineWidth = 1.8;
                ctx.lineCap = 'round';
                ctx.stroke();

                drop.x += 1.8;
                drop.y += drop.speed;

                if (drop.y > canvas.height) {
                    drop.y = -drop.length;
                    drop.x = Math.random() * canvas.width;
                }
            });

            animationFrameId = requestAnimationFrame(render);
        };

        render();

        return () => {
            window.removeEventListener('resize', resizeCanvas);
            cancelAnimationFrame(animationFrameId);
        };
    }, [isRaining, intensity]);

    if (!isRaining) return null;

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
                backgroundColor: 'rgba(15, 23, 42, 0.08)',
            }}
        />
    );
};

export default RainOverlay;
