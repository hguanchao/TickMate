export const buildTree = (nodes: any[], parentId: any) => {
    if (!nodes) return []
    const map = new Map<any, any>()
    const roots: any[] = []
    for (const node of nodes) {
        map.set(node.id, {...node, children: []})
    }
    for (const node of map.values()) {
        if (node.parentId === parentId) {
            roots.push(node)
        } else {
            const parent = map.get(node.parentId)
            if (parent) parent.children.push(node)
        }
    }
    return roots
}

export const findTreeNode = <T extends { id: string; children?: T[] }>(treeList?: T[], id?: string): T | null => {
    if (!treeList || !id) return null
    for (const node of treeList) {
        if (node.id === id) return node
        if (node.children?.length) {
            const found = findTreeNode(node.children, id)
            if (found) return found
        }
    }
    return null
}

export const joinNames = (ids?: string, list?: Array<{ id: string; name?: string }>, separator = '/') => {
    if (!ids || !list) return ''
    return ids
        .split(',')
        .map(id => list.find(item => item.id === id.trim())?.name)
        .filter((name): name is string => Boolean(name))
        .join(separator)
}
