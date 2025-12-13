import React, { useState, useEffect } from 'react';
import { getMessages, sendMessage, getUnreadCount } from '../services/messageService';

function MessageComponent() {
    const [messages, setMessages] = useState([]);
    const [newMessage, setNewMessage] = useState('');
    const [unreadCount, setUnreadCount] = useState(0);

    useEffect(() => {
        loadMessages();
        const interval = setInterval(checkNewMessages, 5000);
        return () => clearInterval(interval);
    }, []);

    const loadMessages = async () => {
        const data = await getMessages();
        setMessages(data);
        const count = await getUnreadCount();
        setUnreadCount(count);
    };

    const sendNewMessage = async (receiverId, content) => {
        await sendMessage(receiverId, content);
        setNewMessage('');
        loadMessages();
    };

    return (
        <div className="messages-container">
            <div className="unread-badge">
                رسائل غير مقروءة: {unreadCount}
            </div>
            {/* عرض الرسائل */}
        </div>
    );
}