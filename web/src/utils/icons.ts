import type {Component} from 'vue'
import ArrowLeft from '~icons/lucide/arrow-left'
import ArrowRight from '~icons/lucide/arrow-right'
import Bell from '~icons/lucide/bell'
import Bookmark from '~icons/lucide/bookmark'
import Box from '~icons/lucide/box'
import Briefcase from '~icons/lucide/briefcase'
import Building from '~icons/lucide/building'
import Calendar from '~icons/lucide/calendar'
import ChartColumn from '~icons/lucide/chart-column'
import Check from '~icons/lucide/check'
import ChevronDown from '~icons/lucide/chevron-down'
import ChevronRight from '~icons/lucide/chevron-right'
import CircleCheck from '~icons/lucide/circle-check'
import CirclePlus from '~icons/lucide/circle-plus'
import CircleQuestionMark from '~icons/lucide/circle-question-mark'
import CircleUser from '~icons/lucide/circle-user'
import CircleX from '~icons/lucide/circle-x'
import Clipboard from '~icons/lucide/clipboard'
import ClipboardList from '~icons/lucide/clipboard-list'
import Clock from '~icons/lucide/clock'
import ComponentIcon from '~icons/lucide/component'
import Copy from '~icons/lucide/copy'
import CreditCard from '~icons/lucide/credit-card'
import Database from '~icons/lucide/database'
import Download from '~icons/lucide/download'
import Ellipsis from '~icons/lucide/ellipsis'
import EllipsisVertical from '~icons/lucide/ellipsis-vertical'
import Eye from '~icons/lucide/eye'
import EyeOff from '~icons/lucide/eye-off'
import File from '~icons/lucide/file'
import FileText from '~icons/lucide/file-text'
import Filter from '~icons/lucide/filter'
import Flag from '~icons/lucide/flag'
import Folder from '~icons/lucide/folder'
import Globe from '~icons/lucide/globe'
import Grid2x2 from '~icons/lucide/grid-2x2'
import Heart from '~icons/lucide/heart'
import House from '~icons/lucide/house'
import Image from '~icons/lucide/image'
import Info from '~icons/lucide/info'
import KeyRound from '~icons/lucide/key-round'
import Layers from '~icons/lucide/layers'
import LayoutDashboard from '~icons/lucide/layout-dashboard'
import Link from '~icons/lucide/link'
import List from '~icons/lucide/list'
import ListChecks from '~icons/lucide/list-checks'
import Lock from '~icons/lucide/lock'
import LogIn from '~icons/lucide/log-in'
import LogOut from '~icons/lucide/log-out'
import Mail from '~icons/lucide/mail'
import MapPin from '~icons/lucide/map-pin'
import Menu from '~icons/lucide/menu'
import Minus from '~icons/lucide/minus'
import Package from '~icons/lucide/package'
import PanelLeftClose from '~icons/lucide/panel-left-close'
import PanelLeftOpen from '~icons/lucide/panel-left-open'
import Pencil from '~icons/lucide/pencil'
import Phone from '~icons/lucide/phone'
import Plus from '~icons/lucide/plus'
import Printer from '~icons/lucide/printer'
import RefreshCw from '~icons/lucide/refresh-cw'
import Route from '~icons/lucide/route'
import Save from '~icons/lucide/save'
import Search from '~icons/lucide/search'
import Settings from '~icons/lucide/settings'
import ShieldCheck from '~icons/lucide/shield-check'
import SlidersHorizontal from '~icons/lucide/sliders-horizontal'
import Sparkles from '~icons/lucide/sparkles'
import Star from '~icons/lucide/star'
import Table from '~icons/lucide/table'
import Tag from '~icons/lucide/tag'
import Tags from '~icons/lucide/tags'
import Trash from '~icons/lucide/trash'
import Truck from '~icons/lucide/truck'
import Upload from '~icons/lucide/upload'
import User from '~icons/lucide/user'
import UserCog from '~icons/lucide/user-cog'
import UserRound from '~icons/lucide/user-round'
import UserRoundCheck from '~icons/lucide/user-round-check'
import Users from '~icons/lucide/users'
import Wallet from '~icons/lucide/wallet'
import X from '~icons/lucide/x'

const iconMap: Record<string, Component> = {
    'arrow-left': ArrowLeft,
    'arrow-right': ArrowRight,
    'bell': Bell,
    'bookmark': Bookmark,
    'box': Box,
    'briefcase': Briefcase,
    'building': Building,
    'calendar': Calendar,
    'chart-column': ChartColumn,
    'check': Check,
    'chevron-down': ChevronDown,
    'chevron-right': ChevronRight,
    'circle-check': CircleCheck,
    'circle-plus': CirclePlus,
    'circle-question-mark': CircleQuestionMark,
    'circle-user': CircleUser,
    'circle-x': CircleX,
    'clipboard': Clipboard,
    'clipboard-list': ClipboardList,
    'clock': Clock,
    'component': ComponentIcon,
    'copy': Copy,
    'credit-card': CreditCard,
    'database': Database,
    'download': Download,
    'ellipsis': Ellipsis,
    'ellipsis-vertical': EllipsisVertical,
    'eye': Eye,
    'eye-off': EyeOff,
    'file': File,
    'file-text': FileText,
    'filter': Filter,
    'flag': Flag,
    'folder': Folder,
    'globe': Globe,
    'grid-2x2': Grid2x2,
    'heart': Heart,
    'house': House,
    'image': Image,
    'info': Info,
    'key-round': KeyRound,
    'layers': Layers,
    'layout-dashboard': LayoutDashboard,
    'link': Link,
    'list': List,
    'list-checks': ListChecks,
    'lock': Lock,
    'log-in': LogIn,
    'log-out': LogOut,
    'mail': Mail,
    'map-pin': MapPin,
    'menu': Menu,
    'minus': Minus,
    'package': Package,
    'panel-left-close': PanelLeftClose,
    'panel-left-open': PanelLeftOpen,
    'pencil': Pencil,
    'phone': Phone,
    'plus': Plus,
    'printer': Printer,
    'refresh-cw': RefreshCw,
    'route': Route,
    'save': Save,
    'search': Search,
    'settings': Settings,
    'shield-check': ShieldCheck,
    'sliders-horizontal': SlidersHorizontal,
    'sparkles': Sparkles,
    'star': Star,
    'table': Table,
    'tag': Tag,
    'tags': Tags,
    'trash': Trash,
    'truck': Truck,
    'upload': Upload,
    'user': User,
    'user-cog': UserCog,
    'user-round': UserRound,
    'user-round-check': UserRoundCheck,
    'users': Users,
    'wallet': Wallet,
    'x': X
}

const legacyAliasMap: Record<string, string> = {
    'avatar': 'shield-check',
    'back': 'arrow-left',
    'circle-close': 'circle-x',
    'collection-tag': 'tags',
    'edit-pen': 'pencil',
    'eleme': 'building',
    'element-plus': 'layers',
    'fold': 'panel-left-close',
    'map-location': 'map-pin',
    'memo': 'briefcase',
    'office-building': 'building',
    'picture': 'image',
    'right': 'arrow-right',
    'setting': 'settings',
    'tools': 'settings',
    'user-filled': 'user-round-check'
}

const toIconifyName = (name: string) => {
    return name.replace(/([a-z0-9])([A-Z])/g, '$1-$2').toLowerCase()
}

export const menuIconNames = Object.keys(iconMap).sort()

export const getMenuIcon = (name?: string): Component => {
    if (!name) return Box
    const key = toIconifyName(name)
    const alias = legacyAliasMap[key]
    return iconMap[key] ?? (alias ? iconMap[alias] : undefined) ?? Box
}
